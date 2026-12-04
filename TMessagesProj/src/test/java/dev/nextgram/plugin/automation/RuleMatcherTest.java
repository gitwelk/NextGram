package dev.nextgram.plugin.automation;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.capabilities.ActionType;
import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.ConditionOp;
import dev.nextgram.plugin.v1.capabilities.DialogType;
import dev.nextgram.plugin.v1.capabilities.RuleAction;
import dev.nextgram.plugin.v1.capabilities.RuleCondition;
import dev.nextgram.plugin.v1.capabilities.RuleFilter;
import dev.nextgram.plugin.v1.capabilities.RuleTrigger;
import dev.nextgram.plugin.v1.capabilities.TriggerType;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public class RuleMatcherTest {

    private final RuleMatcher matcher = new RuleMatcher();

    @Test
    public void matchesTriggerAccountAndDialogRestrictions() {
        AutomationRule rule = rule(
                TriggerType.MESSAGE_RECEIVED,
                RuleFilter.builder().build(),
                RuleTrigger.builder()
                        .type(TriggerType.MESSAGE_RECEIVED)
                        .accountIds(new int[]{1})
                        .dialogIds(new long[]{100L})
                        .build()
        );

        assertTrue(matcher.matches(rule, context().build()));
        assertFalse(matcher.matches(rule, context().account(2).validAccounts(Set.of(2)).build()));
        assertFalse(matcher.matches(rule, context().dialogId(200L).build()));
    }

    @Test
    public void rejectsTriggerTypeMismatch() {
        AutomationRule rule = rule(TriggerType.MESSAGE_SENT, RuleFilter.builder().build());
        assertFalse(matcher.matches(rule, context().eventType(TriggerType.MESSAGE_RECEIVED).build()));
        assertTrue(matcher.matches(rule, context().eventType(TriggerType.MESSAGE_SENT).build()));
    }

    @Test
    public void manualContextBypassesTriggerType() {
        AutomationRule rule = rule(TriggerType.MESSAGE_RECEIVED, RuleFilter.builder().build());
        assertTrue(matcher.matches(rule, context().eventType(TriggerType.MANUAL).build()));
    }

    @Test
    public void rejectsSecretProtectedAndDisabledAccount() {
        AutomationRule rule = rule(TriggerType.MESSAGE_RECEIVED, RuleFilter.builder().build());

        assertFalse(matcher.matches(rule, context().secret(true).build()));
        assertFalse(matcher.matches(rule, context().protectedSurface(true).build()));
        assertFalse(matcher.matches(rule, context().account(-1).build()));
        assertFalse(matcher.matches(rule, context().validAccounts(Set.of(2)).build()));
        assertTrue(matcher.matchesIgnoringSafety(rule, context().secret(true).build()));
    }

    @Test
    public void filtersDialogTypeSenderKindAndOutgoing() {
        RuleFilter filter = RuleFilter.builder()
                .dialogTypes(new DialogType[]{DialogType.GROUP})
                .senderIds(new long[]{7L})
                .kinds(new MessageKind[]{MessageKind.PHOTO})
                .outgoing(true)
                .build();
        AutomationRule rule = rule(TriggerType.MESSAGE_RECEIVED, filter);

        assertTrue(matcher.matches(
                rule,
                context()
                        .dialogType(DialogType.GROUP)
                        .senderId(7L)
                        .kind(MessageKind.PHOTO)
                        .outgoing(true)
                        .build()
        ));
        assertFalse(matcher.matches(rule, context().dialogType(DialogType.USER).build()));
        assertFalse(matcher.matches(rule, context().senderId(8L).build()));
        assertFalse(matcher.matches(rule, context().kind(MessageKind.TEXT).build()));
        assertFalse(matcher.matches(rule, context().outgoing(false).build()));
    }

    @Test
    public void memberTriggerAllowsNullKind() {
        AutomationRule rule = rule(
                TriggerType.MEMBER_JOINED,
                RuleFilter.builder().kinds(new MessageKind[]{MessageKind.SERVICE}).build()
        );
        RuleMatcher.MatchContext context = context()
                .eventType(TriggerType.MEMBER_JOINED)
                .kind(null)
                .build();

        assertFalse(matcher.matches(rule, context));
        assertTrue(matcher.matches(
                rule(TriggerType.MEMBER_JOINED, RuleFilter.builder().build()),
                context
        ));
    }

    @Test
    public void evaluatesAllAnyAndNot() {
        RuleCondition textIsHello = leaf(ConditionOp.EQUALS, "text", "hello");
        RuleCondition senderIsAlice = leaf(ConditionOp.EQUALS, "senderName", "alice");

        RuleCondition all = node(ConditionOp.ALL, textIsHello, senderIsAlice);
        RuleCondition any = node(ConditionOp.ANY, textIsHello, senderIsAlice);
        RuleCondition not = node(ConditionOp.NOT, textIsHello);

        assertTrue(matchesCondition(all, "hello", "alice"));
        assertFalse(matchesCondition(all, "hello", "bob"));
        assertTrue(matchesCondition(any, "hello", "bob"));
        assertFalse(matchesCondition(any, "bye", "bob"));
        assertTrue(matchesCondition(not, "bye", "alice"));
        assertFalse(matchesCondition(not, "hello", "alice"));
    }

    @Test
    public void evaluatesEqualsPrefixContainsWildcard() {
        assertTrue(matchesCondition(leaf(ConditionOp.EQUALS, "text", "hello"), "hello", ""));
        assertFalse(matchesCondition(leaf(ConditionOp.EQUALS, "text", "hello"), "hello!", ""));
        assertTrue(matchesCondition(leaf(ConditionOp.PREFIX, "text", "hel"), "hello", ""));
        assertFalse(matchesCondition(leaf(ConditionOp.PREFIX, "text", "ell"), "hello", ""));
        assertTrue(matchesCondition(leaf(ConditionOp.CONTAINS, "text", "ell"), "hello", ""));
        assertFalse(matchesCondition(leaf(ConditionOp.CONTAINS, "text", "xyz"), "hello", ""));
        assertTrue(matchesCondition(leaf(ConditionOp.WILDCARD, "text", "h*o"), "hello", ""));
        assertFalse(matchesCondition(leaf(ConditionOp.WILDCARD, "text", "h*z"), "hello", ""));
    }

    @Test
    public void unknownFieldNeverMatches() {
        assertFalse(matchesCondition(leaf(ConditionOp.EQUALS, "unknown", ""), "hello", ""));
        assertFalse(matchesCondition(leaf(ConditionOp.CONTAINS, "unknown", "ell"), "hello", ""));
    }

    @Test
    public void dialogTitleFieldIsSupported() {
        RuleCondition condition = leaf(ConditionOp.CONTAINS, "dialogTitle", "Team");
        AutomationRule rule = rule(
                TriggerType.MESSAGE_RECEIVED,
                RuleFilter.builder().condition(condition).build()
        );

        assertTrue(matcher.matches(rule, context().dialogTitle("Core Team").build()));
        assertFalse(matcher.matches(rule, context().dialogTitle("Other").build()));
    }

    @Test
    public void textIsCappedAtTenThousandCharacters() {
        String text = "a".repeat(10_000) + "X";
        String pattern = "a".repeat(10_000) + "Y";
        RuleCondition condition = leaf(ConditionOp.EQUALS, "text", pattern);
        AutomationRule rule = rule(
                TriggerType.MESSAGE_RECEIVED,
                RuleFilter.builder().condition(condition).build()
        );

        assertTrue(matcher.matches(rule, context().text(text).build()));
    }

    @Test
    public void missingFilterMatchesEveryEligibleContext() {
        AutomationRule rule = AutomationRule.builder()
                .id("r")
                .enabled(true)
                .trigger(RuleTrigger.builder().type(TriggerType.MESSAGE_RECEIVED).build())
                .actions(List.of(action()))
                .build();
        assertTrue(matcher.matches(rule, context().build()));
    }

    private boolean matchesCondition(RuleCondition condition, String text, String senderName) {
        AutomationRule rule = rule(
                TriggerType.MESSAGE_RECEIVED,
                RuleFilter.builder().condition(condition).build()
        );
        return matcher.matches(rule, context().text(text).senderName(senderName).build());
    }

    private static AutomationRule rule(TriggerType type, RuleFilter filter) {
        return rule(type, filter, RuleTrigger.builder().type(type).build());
    }

    private static AutomationRule rule(TriggerType type, RuleFilter filter, RuleTrigger trigger) {
        return AutomationRule.builder()
                .id("rule")
                .enabled(true)
                .trigger(trigger)
                .filter(filter)
                .actions(List.of(action()))
                .build();
    }

    private static RuleAction action() {
        return RuleAction.builder().type(ActionType.SEND_TEXT).text("reply").build();
    }

    private static RuleCondition leaf(ConditionOp op, String field, String value) {
        return RuleCondition.builder().op(op).field(field).value(value).build();
    }

    private static RuleCondition node(ConditionOp op, RuleCondition... children) {
        return RuleCondition.builder().op(op).children(List.of(children)).build();
    }

    private static RuleMatcher.MatchContext.Builder context() {
        return RuleMatcher.MatchContext.builder()
                .account(1)
                .dialogId(100L)
                .dialogType(DialogType.GROUP)
                .senderId(7L)
                .senderName("alice")
                .dialogTitle("Core Team")
                .kind(MessageKind.TEXT)
                .outgoing(false)
                .text("hello")
                .messageId(5)
                .eventType(TriggerType.MESSAGE_RECEIVED)
                .validAccounts(Collections.singleton(1));
    }
}
