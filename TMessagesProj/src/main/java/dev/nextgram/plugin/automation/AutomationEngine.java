package dev.nextgram.plugin.automation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.LongSupplier;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.capabilities.ActionType;
import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.DeleteRequest;
import dev.nextgram.plugin.v1.capabilities.ForwardRequest;
import dev.nextgram.plugin.v1.capabilities.Origin;
import dev.nextgram.plugin.v1.capabilities.ReactionRequest;
import dev.nextgram.plugin.v1.capabilities.RuleAction;
import dev.nextgram.plugin.v1.capabilities.RuleRunResult;
import dev.nextgram.plugin.v1.capabilities.RuleStatus;
import dev.nextgram.plugin.v1.capabilities.RuleTrigger;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.capabilities.TriggerType;
import dev.nextgram.plugin.host.PluginAutomationEvents;

public final class AutomationEngine {

    public static final String E_AUTOMATION_DISABLED = "E_AUTOMATION_DISABLED";
    public static final String E_PERMISSION = "E_PERMISSION";
    public static final String E_INVALID_ARGUMENT = "E_INVALID_ARGUMENT";
    public static final String E_DUPLICATE_RULE = "E_DUPLICATE_RULE";
    public static final String E_NOT_FOUND = "E_NOT_FOUND";
    public static final String E_RULE_DISABLED = "E_RULE_DISABLED";
    public static final String E_FLOOD_WAIT = "E_FLOOD_WAIT";
    public static final String E_RATE_LIMITED = "E_RATE_LIMITED";
    public static final String E_CONFIRMATION_REQUIRED = "E_CONFIRMATION_REQUIRED";
    public static final String E_ACTION_FAILED = "E_ACTION_FAILED";
    public static final String E_UNSUPPORTED_ACTION = "E_UNSUPPORTED_ACTION";
    public static final String E_SECRET_CHAT = "E_SECRET_CHAT";
    public static final String E_PROTECTED_SURFACE = "E_PROTECTED_SURFACE";
    public static final String E_ACCOUNT_DISABLED = "E_ACCOUNT_DISABLED";
    public static final String GROUP_DELETE_FOR_ALL = "delete_for_all";

    private static final long MIN_SCHEDULE_INTERVAL_MS = 60_000L;
    private static final long DAY_MS = 86_400_000L;

    private final String pluginId;
    private final PluginPermissions permissions;
    private final AutomationLimits limits;
    private final AutomationAudit audit;
    private final ActionExecutor executor;
    private final Switch automationSwitch;
    private final DestructiveConfirmation confirmation;
    private final LongSupplier clock;
    private final RuleMatcher matcher = new RuleMatcher();
    private final Map<String, RuleState> rules = new LinkedHashMap<>();

    public AutomationEngine(
            String pluginId,
            PluginPermissions permissions,
            AutomationLimits limits,
            AutomationAudit audit
    ) {
        this(
                pluginId,
                permissions,
                limits,
                audit,
                ActionExecutor.unavailable(),
                ignored -> false,
                (ignoredPlugin, ignoredGroup) -> false,
                System::currentTimeMillis
        );
    }

    public AutomationEngine(
            String pluginId,
            PluginPermissions permissions,
            AutomationLimits limits,
            AutomationAudit audit,
            ActionExecutor executor
    ) {
        this(
                pluginId,
                permissions,
                limits,
                audit,
                executor,
                ignored -> true,
                (ignoredPlugin, ignoredGroup) -> false,
                System::currentTimeMillis
        );
    }

    public AutomationEngine(
            String pluginId,
            PluginPermissions permissions,
            AutomationLimits limits,
            AutomationAudit audit,
            ActionExecutor executor,
            Switch automationSwitch,
            DestructiveConfirmation confirmation,
            LongSupplier clock
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.limits = limits;
        this.audit = audit;
        this.executor = executor;
        this.automationSwitch = automationSwitch;
        this.confirmation = confirmation;
        this.clock = clock;
    }

    public Registration addRule(AutomationRule rule) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        synchronized (rules) {
            validate(rule);
            rules.put(rule.id(), new RuleState(rule));
        }
        PluginAutomationEvents.state(pluginId, rule.id(), PluginAutomationEvents.STATUS_ADDED, null);
        return new RuleRegistration(rule.id());
    }

    public List<RuleStatus> listRules() {
        long now = clock.getAsLong();
        List<RuleStatus> result = new ArrayList<>();
        synchronized (rules) {
            for (RuleState state : rules.values()) {
                result.add(new RuleStatus(
                        state.rule.id(),
                        state.enabled,
                        state.lastRunAt,
                        nextRunAt(state, now),
                        state.lastError,
                        runsToday(state, now)
                ));
            }
        }
        return result;
    }

    public void setRuleEnabled(String ruleId, boolean enabled) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        boolean changed = false;
        synchronized (rules) {
            RuleState state = rules.get(ruleId);
            if (state != null && state.enabled != enabled) {
                state.enabled = enabled;
                changed = true;
            }
        }
        if (changed) {
            PluginAutomationEvents.state(
                    pluginId,
                    ruleId,
                    enabled ? PluginAutomationEvents.STATUS_ENABLED : PluginAutomationEvents.STATUS_DISABLED,
                    null);
        }
    }

    public void removeRule(String ruleId) {
        permissions.require(Permissions.MESSAGES_AUTOMATION);
        boolean removed;
        synchronized (rules) {
            removed = rules.remove(ruleId) != null;
        }
        if (removed) {
            PluginAutomationEvents.state(
                    pluginId, ruleId, PluginAutomationEvents.STATUS_REMOVED, null);
        }
    }

    public AutomationRule getRule(String ruleId) {
        synchronized (rules) {
            RuleState state = rules.get(ruleId);
            return state != null ? state.rule : null;
        }
    }

    public List<RuleRunResult> matchesAndRun(RuleMatcher.MatchContext context) {
        if (context == null || !permissions.isGranted(Permissions.MESSAGES_AUTOMATION)) {
            return Collections.emptyList();
        }
        if (!automationSwitch.automationAllowed(pluginId)) {
            return Collections.emptyList();
        }
        List<RuleState> active = new ArrayList<>();
        synchronized (rules) {
            for (RuleState state : rules.values()) {
                if (state.enabled) {
                    active.add(state);
                }
            }
        }
        long now = clock.getAsLong();
        List<RuleRunResult> results = new ArrayList<>();
        for (RuleState state : active) {
            if (!matcher.matchesIgnoringSafety(state.rule, context)) {
                continue;
            }
            if (!context.eligible()) {
                audit.skip(pluginId, state.rule.id(), now);
                results.add(new RuleRunResult(false, 0, skipCode(context), now));
                continue;
            }
            results.add(execute(state, context, now));
        }
        return results;
    }

    public CompletableFuture<RuleRunResult> runRule(String ruleId, RuleMatcher.MatchContext manualContext) {
        long now = clock.getAsLong();
        if (!permissions.isGranted(Permissions.MESSAGES_AUTOMATION)) {
            return completed(result(E_PERMISSION, now));
        }
        if (!automationSwitch.automationAllowed(pluginId)) {
            String code = automationSwitch.denialCode(pluginId);
            return completed(result(code != null ? code : E_AUTOMATION_DISABLED, now));
        }
        RuleState state;
        synchronized (rules) {
            state = rules.get(ruleId);
        }
        if (state == null) {
            return completed(result(E_NOT_FOUND, now));
        }
        if (!state.enabled) {
            return completed(result(E_RULE_DISABLED, now));
        }
        RuleMatcher.MatchContext context = manualContext != null
                ? manualContext
                : manualContext(state.rule.trigger());
        if (!context.eligible()) {
            audit.skip(pluginId, state.rule.id(), now);
            return completed(result(skipCode(context), now));
        }
        return completed(execute(state, context, now));
    }

    public RuleMatcher.MatchContext manualContext(String ruleId) {
        RuleState state;
        synchronized (rules) {
            state = rules.get(ruleId);
        }
        return manualContext(state != null ? state.rule.trigger() : null);
    }

    private RuleRunResult execute(
            RuleState state,
            RuleMatcher.MatchContext context,
            long now
    ) {
        if (limits.isFloodWaiting(pluginId, now)) {
            audit.floodWait(pluginId, state.rule.id(), now);
            state.lastError = E_FLOOD_WAIT;
            return new RuleRunResult(false, 0, E_FLOOD_WAIT, now);
        }
        boolean stopOnError = state.rule.limits() != null && state.rule.limits().stopOnError();
        int actionsRun = 0;
        String firstError = "";
        boolean floodWait = false;
        for (RuleAction action : state.rule.actions()) {
            String gate = gate(action, context, state.rule, now);
            if (gate != null) {
                if (firstError.isEmpty()) {
                    firstError = gate;
                }
                if (stopOnError) {
                    break;
                }
                continue;
            }
            try {
                dispatch(action, context, state.rule).join();
                actionsRun++;
            } catch (RuntimeException error) {
                Throwable cause = error instanceof CompletionException && error.getCause() != null
                        ? error.getCause()
                        : error;
                String code = errorCode(cause);
                if (cause instanceof FloodWaitException wait) {
                    limits.noteFloodWait(pluginId, wait.untilMs());
                    floodWait = true;
                }
                if (firstError.isEmpty()) {
                    firstError = code;
                }
                if (stopOnError || floodWait) {
                    break;
                }
            }
        }
        if (firstError.isEmpty()) {
            audit.run(pluginId, state.rule.id(), actionsRun, now);
        } else if (floodWait) {
            audit.floodWait(pluginId, state.rule.id(), now);
        } else {
            audit.error(pluginId, state.rule.id(), actionsRun, firstError, now);
        }
        state.lastRunAt = now;
        state.lastError = firstError;
        state.runTimes.addLast(now);
        while (!state.runTimes.isEmpty() && state.runTimes.peekFirst() <= now - DAY_MS) {
            state.runTimes.removeFirst();
        }
        boolean ran = firstError.isEmpty() || actionsRun > 0;
        PluginAutomationEvents.state(
                pluginId,
                state.rule.id(),
                firstError.isEmpty()
                        ? PluginAutomationEvents.STATUS_RUN_OK
                        : PluginAutomationEvents.STATUS_RUN_FAILED,
                firstError.isEmpty() ? null : firstError);
        return new RuleRunResult(ran, actionsRun, firstError, now);
    }

    private String gate(
            RuleAction action,
            RuleMatcher.MatchContext context,
            AutomationRule rule,
            long now
    ) {
        ActionType type = action.type();
        if (type == null) {
            return E_INVALID_ARGUMENT;
        }
        switch (type) {
            case SEND_TEXT, SEND_MEDIA -> {
                if (!permissions.isGranted(Permissions.MESSAGES_SEND)) {
                    return E_PERMISSION;
                }
            }
            case DELETE -> {
                if (!permissions.isGranted(Permissions.MESSAGES_MODIFY)) {
                    return E_PERMISSION;
                }
            }
            case DELETE_FOR_ALL -> {
                if (!permissions.isGranted(Permissions.MESSAGES_MODIFY)) {
                    return E_PERMISSION;
                }
                if (!confirmation.isConfirmed(pluginId, GROUP_DELETE_FOR_ALL)) {
                    return E_CONFIRMATION_REQUIRED;
                }
            }
            case FORWARD -> {
                if (!permissions.isGranted(Permissions.MESSAGES_MODIFY)
                        || !permissions.isGranted(Permissions.MESSAGES_SEND)) {
                    return E_PERMISSION;
                }
            }
            case REACT -> {
                if (!permissions.isGranted(Permissions.MESSAGES_REACT)) {
                    return E_PERMISSION;
                }
            }
            case NOTIFY -> {
                if (!permissions.isGranted(Permissions.NOTIFICATIONS_MANAGE)) {
                    return E_PERMISSION;
                }
            }
            case CALL_HANDLER -> {
            }
        }
        if (type == ActionType.SEND_MEDIA) {
            return E_UNSUPPORTED_ACTION;
        }
        if (type == ActionType.SEND_TEXT
                && !limits.allowSend(pluginId, context.account(), rule.limits(), now)) {
            return E_RATE_LIMITED;
        }
        if ((type == ActionType.DELETE || type == ActionType.DELETE_FOR_ALL)
                && !limits.allowDelete(pluginId, context.account(), rule.limits(), now)) {
            return E_RATE_LIMITED;
        }
        return null;
    }

    private CompletableFuture<?> dispatch(
            RuleAction action,
            RuleMatcher.MatchContext context,
            AutomationRule rule
    ) {
        long dialogId = action.targetDialogId() != 0 ? action.targetDialogId() : context.dialogId();
        int messageId = action.messageId() != 0 ? action.messageId() : context.messageId();
        int[] messageIds = messageId != 0 ? new int[]{messageId} : new int[0];
        switch (action.type()) {
            case SEND_TEXT:
                return executor.sendText(SendTextRequest.builder()
                        .account(context.account())
                        .dialogId(dialogId)
                        .text(action.text())
                        .origin(origin(rule))
                        .build());
            case DELETE:
                return executor.delete(DeleteRequest.builder()
                        .account(context.account())
                        .dialogId(dialogId)
                        .messageIds(messageIds)
                        .mode(DeleteMode.FOR_ME)
                        .origin(origin(rule))
                        .build());
            case DELETE_FOR_ALL:
                return executor.delete(DeleteRequest.builder()
                        .account(context.account())
                        .dialogId(dialogId)
                        .messageIds(messageIds)
                        .mode(DeleteMode.FOR_ALL)
                        .origin(origin(rule))
                        .build());
            case FORWARD:
                return executor.forward(ForwardRequest.builder()
                        .account(context.account())
                        .fromDialogId(context.dialogId())
                        .toDialogId(dialogId)
                        .messageIds(messageIds)
                        .build());
            case REACT:
                return executor.react(ReactionRequest.builder()
                        .account(context.account())
                        .dialogId(dialogId)
                        .messageId(messageId)
                        .reaction(action.reaction())
                        .build());
            case NOTIFY:
                return executor.notify(context.account(), dialogId, action.text());
            case CALL_HANDLER:
                return executor.callHandler(rule.id(), action.handlerName(), context);
            case SEND_MEDIA:
                return failed(E_UNSUPPORTED_ACTION);
        }
        return failed(E_INVALID_ARGUMENT);
    }

    private static Origin origin(AutomationRule rule) {
        RuleTrigger trigger = rule.trigger();
        TriggerType type = trigger != null ? trigger.type() : TriggerType.MANUAL;
        if (type == TriggerType.SCHEDULE) {
            return Origin.SCHEDULE;
        }
        if (type == TriggerType.MANUAL) {
            return Origin.PLUGIN_UI;
        }
        return Origin.EVENT;
    }

    private RuleMatcher.MatchContext manualContext(RuleTrigger trigger) {
        int account = trigger != null && trigger.accountIds().length > 0
                ? trigger.accountIds()[0]
                : 0;
        long dialogId = trigger != null && trigger.dialogIds().length > 0
                ? trigger.dialogIds()[0]
                : 0;
        Set<Integer> validAccounts = account >= 0
                ? Collections.singleton(account)
                : Collections.emptySet();
        return RuleMatcher.MatchContext.builder()
                .account(account)
                .dialogId(dialogId)
                .eventType(TriggerType.MANUAL)
                .validAccounts(validAccounts)
                .build();
    }

    private void validate(AutomationRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException(E_INVALID_ARGUMENT);
        }
        String id = rule.id();
        if (id.trim().isEmpty() || id.length() > 64) {
            throw new IllegalArgumentException(E_INVALID_ARGUMENT);
        }
        if (rules.containsKey(id)) {
            throw new IllegalArgumentException(E_DUPLICATE_RULE);
        }
        RuleTrigger trigger = rule.trigger();
        if (trigger == null || trigger.type() == null) {
            throw new IllegalArgumentException(E_INVALID_ARGUMENT);
        }
        if (trigger.type() == TriggerType.SCHEDULE) {
            if (trigger.intervalMs() != 0 && trigger.intervalMs() < MIN_SCHEDULE_INTERVAL_MS) {
                throw new IllegalArgumentException(E_INVALID_ARGUMENT);
            }
            if (trigger.atEpochMs() < 0) {
                throw new IllegalArgumentException(E_INVALID_ARGUMENT);
            }
            if (trigger.intervalMs() <= 0 && trigger.atEpochMs() <= 0) {
                throw new IllegalArgumentException(E_INVALID_ARGUMENT);
            }
        }
        if (rule.actions().isEmpty()) {
            throw new IllegalArgumentException(E_INVALID_ARGUMENT);
        }
        for (RuleAction action : rule.actions()) {
            if (action == null || action.type() == null) {
                throw new IllegalArgumentException(E_INVALID_ARGUMENT);
            }
        }
    }

    private static long nextRunAt(RuleState state, long now) {
        RuleTrigger trigger = state.rule.trigger();
        if (trigger == null || trigger.type() != TriggerType.SCHEDULE) {
            return 0;
        }
        if (trigger.intervalMs() > 0) {
            if (state.lastRunAt > 0) {
                return state.lastRunAt + trigger.intervalMs();
            }
            return trigger.atEpochMs() > 0 ? trigger.atEpochMs() : now;
        }
        return trigger.atEpochMs() > now ? trigger.atEpochMs() : 0;
    }

    private static int runsToday(RuleState state, long now) {
        while (!state.runTimes.isEmpty() && state.runTimes.peekFirst() <= now - DAY_MS) {
            state.runTimes.removeFirst();
        }
        return state.runTimes.size();
    }

    private static String skipCode(RuleMatcher.MatchContext context) {
        if (context.secret()) {
            return E_SECRET_CHAT;
        }
        if (context.protectedSurface()) {
            return E_PROTECTED_SURFACE;
        }
        return E_ACCOUNT_DISABLED;
    }

    private static String errorCode(Throwable error) {
        if (error instanceof FloodWaitException) {
            return E_FLOOD_WAIT;
        }
        if (error instanceof PermissionDeniedException) {
            return E_PERMISSION;
        }
        String message = error.getMessage();
        if (message != null) {
            int cut = message.length();
            int colon = message.indexOf(':');
            if (colon >= 0 && colon < cut) {
                cut = colon;
            }
            int space = message.indexOf(' ');
            if (space >= 0 && space < cut) {
                cut = space;
            }
            String candidate = message.substring(0, cut).trim();
            if (candidate.startsWith("E_") && candidate.length() <= 40) {
                return candidate;
            }
        }
        return E_ACTION_FAILED;
    }

    private static RuleRunResult result(String errorCode, long now) {
        return new RuleRunResult(false, 0, errorCode, now);
    }

    private static CompletableFuture<RuleRunResult> completed(RuleRunResult result) {
        return CompletableFuture.completedFuture(result);
    }

    private static CompletableFuture<?> failed(String errorCode) {
        return CompletableFuture.failedFuture(new IllegalStateException(errorCode));
    }

    private final class RuleRegistration implements Registration {

        private final String ruleId;

        private RuleRegistration(String ruleId) {
            this.ruleId = ruleId;
        }

        @Override
        public void close() {
            synchronized (rules) {
                rules.remove(ruleId);
            }
        }

        @Override
        public boolean isActive() {
            synchronized (rules) {
                return rules.containsKey(ruleId);
            }
        }

        @Override
        public String contributionId() {
            return ruleId;
        }
    }

    private static final class RuleState {

        private final AutomationRule rule;
        private final Deque<Long> runTimes = new ArrayDeque<>();
        private boolean enabled;
        private long lastRunAt;
        private String lastError = "";

        private RuleState(AutomationRule rule) {
            this.rule = rule;
            this.enabled = rule.enabled();
        }
    }

    public interface Switch {

        boolean automationAllowed(String pluginId);

        default String denialCode(String pluginId) {
            return E_AUTOMATION_DISABLED;
        }
    }

    public interface DestructiveConfirmation {

        boolean isConfirmed(String pluginId, String group);
    }

    public interface ActionExecutor {

        CompletableFuture<?> sendText(SendTextRequest request);

        CompletableFuture<?> delete(DeleteRequest request);

        CompletableFuture<?> forward(ForwardRequest request);

        CompletableFuture<?> react(ReactionRequest request);

        CompletableFuture<?> notify(int account, long dialogId, String text);

        CompletableFuture<?> callHandler(
                String ruleId,
                String handlerName,
                RuleMatcher.MatchContext context
        );

        static ActionExecutor unavailable() {
            return new ActionExecutor() {
                @Override
                public CompletableFuture<?> sendText(SendTextRequest request) {
                    return failed(E_ACTION_FAILED);
                }

                @Override
                public CompletableFuture<?> delete(DeleteRequest request) {
                    return failed(E_ACTION_FAILED);
                }

                @Override
                public CompletableFuture<?> forward(ForwardRequest request) {
                    return failed(E_ACTION_FAILED);
                }

                @Override
                public CompletableFuture<?> react(ReactionRequest request) {
                    return failed(E_ACTION_FAILED);
                }

                @Override
                public CompletableFuture<?> notify(int account, long dialogId, String text) {
                    return failed(E_ACTION_FAILED);
                }

                @Override
                public CompletableFuture<?> callHandler(
                        String ruleId,
                        String handlerName,
                        RuleMatcher.MatchContext context
                ) {
                    return failed(E_ACTION_FAILED);
                }
            };
        }
    }

    public static final class FloodWaitException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        private final long untilMs;

        public FloodWaitException(long untilMs) {
            super(E_FLOOD_WAIT);
            this.untilMs = untilMs;
        }

        public long untilMs() {
            return untilMs;
        }
    }
}
