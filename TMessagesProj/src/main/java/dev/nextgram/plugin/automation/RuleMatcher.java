package dev.nextgram.plugin.automation;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.capabilities.AutomationRule;
import dev.nextgram.plugin.v1.capabilities.ConditionOp;
import dev.nextgram.plugin.v1.capabilities.DialogType;
import dev.nextgram.plugin.v1.capabilities.RuleCondition;
import dev.nextgram.plugin.v1.capabilities.RuleFilter;
import dev.nextgram.plugin.v1.capabilities.RuleTrigger;
import dev.nextgram.plugin.v1.capabilities.TriggerType;
import dev.nextgram.plugin.v1.snapshots.MessageKind;

public final class RuleMatcher {

    private static final int MAX_TEXT_LENGTH = 10_000;

    public boolean matches(AutomationRule rule, MatchContext context) {
        if (rule == null || context == null || !context.eligible()) {
            return false;
        }
        return matchesIgnoringSafety(rule, context);
    }

    public boolean matchesIgnoringSafety(AutomationRule rule, MatchContext context) {
        if (rule == null || context == null) {
            return false;
        }
        return matchesTrigger(rule.trigger(), context) && matchesFilter(rule.filter(), context);
    }

    private static boolean matchesTrigger(RuleTrigger trigger, MatchContext context) {
        if (trigger == null || trigger.type() == null) {
            return false;
        }
        if (context.eventType() != TriggerType.MANUAL && trigger.type() != context.eventType()) {
            return false;
        }
        if (!contains(trigger.accountIds(), context.account())) {
            return false;
        }
        if (!contains(trigger.dialogIds(), context.dialogId())) {
            return false;
        }
        return true;
    }

    private static boolean matchesFilter(RuleFilter filter, MatchContext context) {
        if (filter == null) {
            return true;
        }
        DialogType[] dialogTypes = filter.dialogTypes();
        if (dialogTypes.length > 0 && !contains(dialogTypes, context.dialogType())) {
            return false;
        }
        if (filter.senderIds().length > 0 && !contains(filter.senderIds(), context.senderId())) {
            return false;
        }
        MessageKind[] kinds = filter.kinds();
        if (kinds.length > 0 && !contains(kinds, context.kind())) {
            return false;
        }
        if (filter.outgoing() && !context.outgoing()) {
            return false;
        }
        RuleCondition condition = filter.condition();
        return condition == null || evaluate(condition, context);
    }

    private static boolean evaluate(RuleCondition condition, MatchContext context) {
        ConditionOp op = condition.op();
        if (op == null) {
            return false;
        }
        return switch (op) {
            case ALL -> evaluateAll(condition, context);
            case ANY -> evaluateAny(condition, context);
            case NOT -> !condition.children().isEmpty() && !evaluateAll(condition, context);
            case EQUALS -> matchesLeaf(condition, context, LeafOp.EQUALS);
            case PREFIX -> matchesLeaf(condition, context, LeafOp.PREFIX);
            case CONTAINS -> matchesLeaf(condition, context, LeafOp.CONTAINS);
            case WILDCARD -> matchesLeaf(condition, context, LeafOp.WILDCARD);
        };
    }

    private static boolean evaluateAll(RuleCondition condition, MatchContext context) {
        for (RuleCondition child : condition.children()) {
            if (child == null || !evaluate(child, context)) {
                return false;
            }
        }
        return true;
    }

    private static boolean evaluateAny(RuleCondition condition, MatchContext context) {
        for (RuleCondition child : condition.children()) {
            if (child != null && evaluate(child, context)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesLeaf(RuleCondition condition, MatchContext context, LeafOp op) {
        String value = fieldValue(condition.field(), context);
        if (value == null) {
            return false;
        }
        String text = truncate(value);
        String pattern = truncate(condition.value());
        return switch (op) {
            case EQUALS -> text.equals(pattern);
            case PREFIX -> text.startsWith(pattern);
            case CONTAINS -> text.contains(pattern);
            case WILDCARD -> new WildcardMatcher().matches(pattern, text);
        };
    }

    private static String fieldValue(String field, MatchContext context) {
        if (field == null) {
            return null;
        }
        return switch (field) {
            case "text" -> context.text();
            case "senderName" -> context.senderName();
            case "dialogTitle" -> context.dialogTitle();
            default -> null;
        };
    }

    private static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() > MAX_TEXT_LENGTH ? value.substring(0, MAX_TEXT_LENGTH) : value;
    }

    private static boolean contains(int[] values, int value) {
        if (values == null || values.length == 0) {
            return true;
        }
        for (int candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(long[] values, long value) {
        if (values == null || values.length == 0) {
            return true;
        }
        for (long candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }

    private static <T> boolean contains(T[] values, T value) {
        if (values == null || values.length == 0) {
            return true;
        }
        if (value == null) {
            return false;
        }
        for (T candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }

    private enum LeafOp {
        EQUALS,
        PREFIX,
        CONTAINS,
        WILDCARD
    }

    public static final class MatchContext {

        private final int account;
        private final long dialogId;
        private final DialogType dialogType;
        private final long senderId;
        private final String senderName;
        private final String dialogTitle;
        private final MessageKind kind;
        private final boolean outgoing;
        private final String text;
        private final int messageId;
        private final boolean secret;
        private final boolean protectedSurface;
        private final TriggerType eventType;
        private final Set<Integer> validAccounts;

        private MatchContext(Builder builder) {
            this.account = builder.account;
            this.dialogId = builder.dialogId;
            this.dialogType = builder.dialogType;
            this.senderId = builder.senderId;
            this.senderName = builder.senderName != null ? builder.senderName : "";
            this.dialogTitle = builder.dialogTitle != null ? builder.dialogTitle : "";
            this.kind = builder.kind;
            this.outgoing = builder.outgoing;
            this.text = builder.text != null ? builder.text : "";
            this.messageId = builder.messageId;
            this.secret = builder.secret;
            this.protectedSurface = builder.protectedSurface;
            this.eventType = builder.eventType != null ? builder.eventType : TriggerType.MANUAL;
            this.validAccounts = builder.validAccounts != null
                    ? Collections.unmodifiableSet(new LinkedHashSet<>(builder.validAccounts))
                    : null;
        }

        public static Builder builder() {
            return new Builder();
        }

        public int account() {
            return account;
        }

        public long dialogId() {
            return dialogId;
        }

        public DialogType dialogType() {
            return dialogType;
        }

        public long senderId() {
            return senderId;
        }

        public String senderName() {
            return senderName;
        }

        public String dialogTitle() {
            return dialogTitle;
        }

        public MessageKind kind() {
            return kind;
        }

        public boolean outgoing() {
            return outgoing;
        }

        public String text() {
            return text;
        }

        public int messageId() {
            return messageId;
        }

        public boolean secret() {
            return secret;
        }

        public boolean protectedSurface() {
            return protectedSurface;
        }

        public TriggerType eventType() {
            return eventType;
        }

        public boolean eligible() {
            return !secret
                    && !protectedSurface
                    && account >= 0
                    && (validAccounts == null || validAccounts.contains(account));
        }

        public static final class Builder {

            private int account;
            private long dialogId;
            private DialogType dialogType;
            private long senderId;
            private String senderName;
            private String dialogTitle;
            private MessageKind kind;
            private boolean outgoing;
            private String text;
            private int messageId;
            private boolean secret;
            private boolean protectedSurface;
            private TriggerType eventType;
            private Set<Integer> validAccounts;

            private Builder() {
            }

            public Builder account(int account) {
                this.account = account;
                return this;
            }

            public Builder dialogId(long dialogId) {
                this.dialogId = dialogId;
                return this;
            }

            public Builder dialogType(DialogType dialogType) {
                this.dialogType = dialogType;
                return this;
            }

            public Builder senderId(long senderId) {
                this.senderId = senderId;
                return this;
            }

            public Builder senderName(String senderName) {
                this.senderName = senderName;
                return this;
            }

            public Builder dialogTitle(String dialogTitle) {
                this.dialogTitle = dialogTitle;
                return this;
            }

            public Builder kind(MessageKind kind) {
                this.kind = kind;
                return this;
            }

            public Builder outgoing(boolean outgoing) {
                this.outgoing = outgoing;
                return this;
            }

            public Builder text(String text) {
                this.text = text;
                return this;
            }

            public Builder messageId(int messageId) {
                this.messageId = messageId;
                return this;
            }

            public Builder secret(boolean secret) {
                this.secret = secret;
                return this;
            }

            public Builder protectedSurface(boolean protectedSurface) {
                this.protectedSurface = protectedSurface;
                return this;
            }

            public Builder eventType(TriggerType eventType) {
                this.eventType = eventType;
                return this;
            }

            public Builder validAccounts(Set<Integer> validAccounts) {
                this.validAccounts = validAccounts;
                return this;
            }

            public MatchContext build() {
                return new MatchContext(this);
            }
        }
    }
}
