package dev.nextgram.plugin.automation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.host.PluginAuditLog;
import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.capabilities.ActionType;
import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.RuleAction;
import dev.nextgram.plugin.v1.capabilities.RuleLimits;
import dev.nextgram.plugin.v1.capabilities.RuleRunResult;
import dev.nextgram.plugin.v1.capabilities.RuleStatus;
import dev.nextgram.plugin.v1.capabilities.RuleTrigger;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.capabilities.TriggerType;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public class AutomationEngineTest {

    private static final String PLUGIN = "dev.example.automation";

    @Test
    public void disabledRuleIsInertAndToggleWorks() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", false, TriggerType.MESSAGE_RECEIVED, List.of(action(ActionType.SEND_TEXT))));

        assertTrue(engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).isEmpty());
        assertTrue(executor.calls.isEmpty());
        assertFalse(engine.listRules().get(0).enabled());

        engine.setRuleEnabled("rule", true);
        assertEquals(1, engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).size());
        assertEquals(1, executor.calls.size());

        engine.setRuleEnabled("rule", false);
        assertTrue(engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).isEmpty());
        assertEquals(1, executor.calls.size());
        assertEquals(1, engine.listRules().size());
    }

    @Test
    public void removedRuleIsGone() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", true, TriggerType.MESSAGE_RECEIVED, List.of(action(ActionType.SEND_TEXT))));

        engine.removeRule("rule");

        assertNull(engine.getRule("rule"));
        assertTrue(engine.listRules().isEmpty());
        assertEquals(AutomationEngine.E_NOT_FOUND, engine.runRule("rule", null).join().errorCode());
        assertTrue(executor.calls.isEmpty());
    }

    @Test
    public void secretAndProtectedContextsAreSkippedWithoutContent() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationAudit audit = audit();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit, new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", true, TriggerType.MESSAGE_RECEIVED, List.of(action(ActionType.SEND_TEXT))));

        List<RuleRunResult> secret = engine.matchesAndRun(contextBuilder(TriggerType.MESSAGE_RECEIVED).secret(true).build());
        List<RuleRunResult> protectedSurface = engine.matchesAndRun(
                contextBuilder(TriggerType.MESSAGE_RECEIVED).protectedSurface(true).build()
        );

        assertEquals(AutomationEngine.E_SECRET_CHAT, secret.get(0).errorCode());
        assertEquals(AutomationEngine.E_PROTECTED_SURFACE, protectedSurface.get(0).errorCode());
        assertTrue(executor.calls.isEmpty());
        assertEquals(2, audit.entries(PLUGIN).size());
        assertTrue(audit.entries(PLUGIN).stream().allMatch(entry -> AutomationAudit.SKIP.equals(entry.kind())));
    }

    @Test
    public void destructiveActionRequiresConfirmation() {
        AutomationAudit audit = audit();
        RecordingExecutor deniedExecutor = new RecordingExecutor();
        AutomationEngine denied = engine(
                permissions(),
                deniedExecutor,
                new AutomationLimits(),
                audit,
                new long[]{1_000L},
                true,
                false
        );
        denied.addRule(rule("delete", true, TriggerType.MESSAGE_RECEIVED, List.of(deleteForAll())));

        RuleRunResult deniedResult = denied.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(AutomationEngine.E_CONFIRMATION_REQUIRED, deniedResult.errorCode());
        assertTrue(deniedExecutor.deletes.isEmpty());
        assertEquals(AutomationEngine.E_CONFIRMATION_REQUIRED, audit.entries(PLUGIN).get(0).errorCode());

        RecordingExecutor confirmedExecutor = new RecordingExecutor();
        AutomationEngine confirmed = engine(
                permissions(),
                confirmedExecutor,
                new AutomationLimits(),
                audit(),
                new long[]{1_000L},
                true,
                true
        );
        confirmed.addRule(rule("delete", true, TriggerType.MESSAGE_RECEIVED, List.of(deleteForAll())));

        RuleRunResult confirmedResult = confirmed.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertTrue(confirmedResult.ran());
        assertEquals(1, confirmedExecutor.deletes.size());
        assertEquals(DeleteMode.FOR_ALL, confirmedExecutor.deletes.get(0).mode());
    }

    @Test
    public void stricterRuleLimitCapsActions() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        RuleLimits limits = RuleLimits.builder().maxRunsPerMinute(2).build();
        engine.addRule(rule(
                "rule",
                true,
                TriggerType.MESSAGE_RECEIVED,
                List.of(action(ActionType.SEND_TEXT), action(ActionType.SEND_TEXT), action(ActionType.SEND_TEXT)),
                limits
        ));

        RuleRunResult result = engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(2, result.actionsRun());
        assertEquals(AutomationEngine.E_RATE_LIMITED, result.errorCode());
        assertEquals(2, executor.sends.size());
    }

    @Test
    public void floodWaitPausesRule() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationAudit audit = audit();
        AutomationLimits limits = new AutomationLimits();
        AutomationEngine engine = engine(permissions(), executor, limits, audit, new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", true, TriggerType.MESSAGE_RECEIVED, List.of(action(ActionType.SEND_TEXT))));
        limits.noteFloodWait(PLUGIN, 11_000L);

        RuleRunResult result = engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(AutomationEngine.E_FLOOD_WAIT, result.errorCode());
        assertFalse(result.ran());
        assertTrue(executor.calls.isEmpty());
        assertEquals(AutomationAudit.FLOOD_WAIT, audit.entries(PLUGIN).get(0).kind());
    }

    @Test
    public void runRuleReturnsAutomationDisabledWhenGlobalSwitchIsOff() {
        AutomationEngine engine = engine(
                permissions(),
                new RecordingExecutor(),
                new AutomationLimits(),
                audit(),
                new long[]{1_000L},
                false,
                false
        );
        engine.addRule(rule("rule", true, TriggerType.MANUAL, List.of(action(ActionType.SEND_TEXT))));

        RuleRunResult result = engine.runRule("rule", null).join();

        assertEquals(AutomationEngine.E_AUTOMATION_DISABLED, result.errorCode());
        assertFalse(result.ran());
    }

    @Test
    public void runRuleUsesInjectedDenialCode() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = new AutomationEngine(
                PLUGIN,
                permissions(),
                new AutomationLimits(),
                audit(),
                executor,
                new AutomationEngine.Switch() {
                    @Override
                    public boolean automationAllowed(String pluginId) {
                        return false;
                    }

                    @Override
                    public String denialCode(String pluginId) {
                        return AutomationEngine.E_PERMISSION;
                    }
                },
                (pluginId, group) -> false,
                () -> 1_000L
        );
        engine.addRule(rule("rule", true, TriggerType.MANUAL, List.of(action(ActionType.SEND_TEXT))));

        assertEquals(AutomationEngine.E_PERMISSION, engine.runRule("rule", null).join().errorCode());
        assertTrue(executor.calls.isEmpty());
    }

    @Test
    public void runRuleExecutesWithManualContextFromTrigger() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(AutomationRule.builder()
                .id("manual")
                .enabled(true)
                .trigger(RuleTrigger.builder()
                        .type(TriggerType.MESSAGE_RECEIVED)
                        .accountIds(new int[]{3})
                        .dialogIds(new long[]{30L})
                        .build())
                .actions(List.of(action(ActionType.SEND_TEXT)))
                .build());

        RuleRunResult result = engine.runRule("manual", engine.manualContext("manual")).join();

        assertTrue(result.ran());
        assertEquals(1, executor.sends.size());
        assertEquals(3, executor.sends.get(0).account());
        assertEquals(30L, executor.sends.get(0).dialogId());
    }

    @Test
    public void runRuleOnDisabledRuleIsInert() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", false, TriggerType.MANUAL, List.of(action(ActionType.SEND_TEXT))));

        assertEquals(AutomationEngine.E_RULE_DISABLED, engine.runRule("rule", null).join().errorCode());
        assertTrue(executor.calls.isEmpty());
    }

    @Test
    public void auditIsBoundedAndCarriesNoText() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationAudit audit = audit();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit, new long[]{1_000L}, true, false);
        RuleAction handler = RuleAction.builder()
                .type(ActionType.CALL_HANDLER)
                .handlerName("handle")
                .text("topsecret")
                .build();
        engine.addRule(rule("rule", true, TriggerType.MESSAGE_RECEIVED, List.of(handler)));

        for (int i = 0; i < AutomationAudit.MAX_ENTRIES + 50; i++) {
            engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED));
        }

        List<AutomationAudit.Entry> entries = audit.entries(PLUGIN);
        assertEquals(AutomationAudit.MAX_ENTRIES, entries.size());
        for (AutomationAudit.Entry entry : entries) {
            String serialized = entry.ruleId() + entry.kind() + entry.actionCount() + entry.errorCode();
            assertFalse(serialized.contains("topsecret"));
        }
    }

    @Test
    public void stopOnErrorControlsContinuation() {
        RecordingExecutor failing = new RecordingExecutor();
        failing.failAt = 1;
        AutomationEngine stopping = engine(permissions(), failing, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        stopping.addRule(rule(
                "stop",
                true,
                TriggerType.MESSAGE_RECEIVED,
                List.of(action(ActionType.SEND_TEXT), action(ActionType.SEND_TEXT)),
                RuleLimits.builder().stopOnError(true).build()
        ));

        RuleRunResult stopResult = stopping.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(AutomationEngine.E_ACTION_FAILED, stopResult.errorCode());
        assertEquals(1, failing.calls.size());
        assertEquals(0, stopResult.actionsRun());

        RecordingExecutor continuingExecutor = new RecordingExecutor();
        continuingExecutor.failAt = 1;
        AutomationEngine continuing = engine(
                permissions(),
                continuingExecutor,
                new AutomationLimits(),
                audit(),
                new long[]{1_000L},
                true,
                false
        );
        continuing.addRule(rule(
                "continue",
                true,
                TriggerType.MESSAGE_RECEIVED,
                List.of(action(ActionType.SEND_TEXT), action(ActionType.SEND_TEXT)),
                RuleLimits.builder().stopOnError(false).build()
        ));

        RuleRunResult continueResult = continuing.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(AutomationEngine.E_ACTION_FAILED, continueResult.errorCode());
        assertEquals(2, continuingExecutor.calls.size());
        assertEquals(1, continueResult.actionsRun());
    }

    @Test
    public void actionPermissionIsRequired() {
        TestPermissions permissions = permissions();
        permissions.granted.remove(Permissions.MESSAGES_SEND);
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions, executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(rule("rule", true, TriggerType.MESSAGE_RECEIVED, List.of(action(ActionType.SEND_TEXT))));

        RuleRunResult result = engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertEquals(AutomationEngine.E_PERMISSION, result.errorCode());
        assertTrue(executor.calls.isEmpty());
    }

    @Test
    public void addRuleValidatesIdentityTriggerAndActions() {
        AutomationEngine engine = engine(
                permissions(),
                new RecordingExecutor(),
                new AutomationLimits(),
                audit(),
                new long[]{1_000L},
                true,
                false
        );

        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                rule("", true, TriggerType.MANUAL, List.of(action(ActionType.SEND_TEXT)))
        ));
        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                rule("x".repeat(65), true, TriggerType.MANUAL, List.of(action(ActionType.SEND_TEXT)))
        ));
        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                rule("empty", true, TriggerType.MANUAL, List.of())
        ));
        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                scheduled("short", 59_999L, 0L)
        ));
        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                scheduled("negative", 0L, -1L)
        ));

        Registration registration = engine.addRule(scheduled("ok", 60_000L, 0L));
        assertTrue(registration.isActive());
        assertEquals("ok", registration.contributionId());
        assertThrows(IllegalArgumentException.class, () -> engine.addRule(
                scheduled("ok", 60_000L, 0L)
        ));
        registration.close();
        assertFalse(registration.isActive());
        assertNull(engine.getRule("ok"));
    }

    @Test
    public void listRulesReportsScheduleAndState() {
        AutomationEngine engine = engine(
                permissions(),
                new RecordingExecutor(),
                new AutomationLimits(),
                audit(),
                new long[]{1_000L},
                true,
                false
        );
        engine.addRule(scheduled("scheduled", 120_000L, 0L));

        RuleStatus status = engine.listRules().get(0);

        assertEquals("scheduled", status.id());
        assertTrue(status.enabled());
        assertEquals(1_000L, status.nextRunAt());
        assertEquals(0, status.runsToday());
        assertEquals("", status.lastError());
    }

    @Test
    public void forwardingReactionAndNotificationDispatch() {
        RecordingExecutor executor = new RecordingExecutor();
        AutomationEngine engine = engine(permissions(), executor, new AutomationLimits(), audit(), new long[]{1_000L}, true, false);
        engine.addRule(rule(
                "multi",
                true,
                TriggerType.MESSAGE_RECEIVED,
                List.of(
                        RuleAction.builder()
                                .type(ActionType.FORWARD)
                                .messageId(5)
                                .targetDialogId(200L)
                                .build(),
                        RuleAction.builder()
                                .type(ActionType.REACT)
                                .messageId(5)
                                .reaction("like")
                                .build(),
                        RuleAction.builder()
                                .type(ActionType.NOTIFY)
                                .text("ping")
                                .build()
                )
        ));

        RuleRunResult result = engine.matchesAndRun(context(TriggerType.MESSAGE_RECEIVED)).get(0);

        assertTrue(result.ran());
        assertEquals(1, executor.forwards.size());
        assertEquals(200L, executor.forwards.get(0).toDialogId());
        assertEquals(1, executor.reactions.size());
        assertEquals("like", executor.reactions.get(0).reaction());
        assertEquals(List.of("ping"), executor.notifications);
    }

    private static AutomationRule rule(
            String id,
            boolean enabled,
            TriggerType type,
            List<RuleAction> actions
    ) {
        return rule(id, enabled, type, actions, null);
    }

    private static AutomationRule rule(
            String id,
            boolean enabled,
            TriggerType type,
            List<RuleAction> actions,
            RuleLimits limits
    ) {
        return AutomationRule.builder()
                .id(id)
                .enabled(enabled)
                .trigger(RuleTrigger.builder().type(type).build())
                .actions(actions)
                .limits(limits)
                .build();
    }

    private static AutomationRule scheduled(String id, long intervalMs, long atEpochMs) {
        return AutomationRule.builder()
                .id(id)
                .enabled(true)
                .trigger(RuleTrigger.builder()
                        .type(TriggerType.SCHEDULE)
                        .intervalMs(intervalMs)
                        .atEpochMs(atEpochMs)
                        .build())
                .actions(List.of(action(ActionType.SEND_TEXT)))
                .build();
    }

    private static RuleAction action(ActionType type) {
        return RuleAction.builder().type(type).text("reply").messageId(5).build();
    }

    private static RuleAction deleteForAll() {
        return RuleAction.builder().type(ActionType.DELETE_FOR_ALL).messageId(5).build();
    }

    private static RuleMatcher.MatchContext context(TriggerType eventType) {
        return contextBuilder(eventType).build();
    }

    private static RuleMatcher.MatchContext.Builder contextBuilder(TriggerType eventType) {
        return RuleMatcher.MatchContext.builder()
                .account(1)
                .dialogId(100L)
                .dialogType(dev.nextgram.plugin.v1.capabilities.DialogType.GROUP)
                .senderId(7L)
                .senderName("alice")
                .dialogTitle("Core Team")
                .kind(MessageKind.TEXT)
                .outgoing(false)
                .text("hello")
                .messageId(5)
                .eventType(eventType)
                .validAccounts(Set.of(1));
    }

    private static AutomationEngine engine(
            TestPermissions permissions,
            RecordingExecutor executor,
            AutomationLimits limits,
            AutomationAudit audit,
            long[] now,
            boolean allowed,
            boolean confirmed
    ) {
        return new AutomationEngine(
                PLUGIN,
                permissions,
                limits,
                audit,
                executor,
                ignored -> allowed,
                (ignoredPlugin, ignoredGroup) -> confirmed,
                () -> now[0]
        );
    }

    private static TestPermissions permissions() {
        TestPermissions permissions = new TestPermissions();
        permissions.granted.add(Permissions.MESSAGES_AUTOMATION);
        permissions.granted.add(Permissions.MESSAGES_SEND);
        permissions.granted.add(Permissions.MESSAGES_MODIFY);
        permissions.granted.add(Permissions.MESSAGES_REACT);
        permissions.granted.add(Permissions.NOTIFICATIONS_MANAGE);
        return permissions;
    }

    private static AutomationAudit audit() {
        return new AutomationAudit(new PluginAuditLog());
    }

    private static final class TestPermissions implements PluginPermissions {

        private final Set<String> granted = new HashSet<>();

        @Override
        public boolean isGranted(String permission) {
            return granted.contains(permission);
        }

        @Override
        public void require(String permission) {
            if (!granted.contains(permission)) {
                throw new PermissionDeniedException(permission);
            }
        }

        @Override
        public Set<String> granted() {
            return Set.copyOf(granted);
        }
    }

    private static final class RecordingExecutor implements AutomationEngine.ActionExecutor {

        private final List<String> calls = new ArrayList<>();
        private final List<SendTextRequest> sends = new ArrayList<>();
        private final List<DeleteRequest> deletes = new ArrayList<>();
        private final List<ForwardRequest> forwards = new ArrayList<>();
        private final List<ReactionRequest> reactions = new ArrayList<>();
        private final List<String> notifications = new ArrayList<>();
        private int failAt;

        @Override
        public CompletableFuture<?> sendText(SendTextRequest request) {
            sends.add(request);
            return next("send");
        }

        @Override
        public CompletableFuture<?> delete(DeleteRequest request) {
            deletes.add(request);
            return next("delete");
        }

        @Override
        public CompletableFuture<?> forward(ForwardRequest request) {
            forwards.add(request);
            return next("forward");
        }

        @Override
        public CompletableFuture<?> react(ReactionRequest request) {
            reactions.add(request);
            return next("react");
        }

        @Override
        public CompletableFuture<?> notify(int account, long dialogId, String text) {
            notifications.add(text);
            return next("notify");
        }

        @Override
        public CompletableFuture<?> callHandler(
                String ruleId,
                String handlerName,
                RuleMatcher.MatchContext context
        ) {
            return next("handler");
        }

        private CompletableFuture<?> next(String call) {
            calls.add(call);
            if (failAt > 0 && calls.size() == failAt) {
                return CompletableFuture.failedFuture(new IllegalStateException("boom"));
            }
            return CompletableFuture.completedFuture(null);
        }
    }
}
