/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AutomationRule {

    private final String id;
    private final boolean enabled;
    private final RuleTrigger trigger;
    private final RuleFilter filter;
    private final List<RuleAction> actions;
    private final RuleLimits limits;

    private AutomationRule(Builder builder) {
        this.id = builder.id != null ? builder.id : "";
        this.enabled = builder.enabled;
        this.trigger = builder.trigger;
        this.filter = builder.filter;
        this.actions = immutableCopy(builder.actions);
        this.limits = builder.limits;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public RuleTrigger trigger() {
        return trigger;
    }

    public RuleFilter filter() {
        return filter;
    }

    public List<RuleAction> actions() {
        return actions;
    }

    public RuleLimits limits() {
        return limits;
    }

    private static List<RuleAction> immutableCopy(List<RuleAction> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Builder {

        private String id;
        private boolean enabled;
        private RuleTrigger trigger;
        private RuleFilter filter;
        private List<RuleAction> actions;
        private RuleLimits limits;

        private Builder() {
        }

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder trigger(RuleTrigger trigger) {
            this.trigger = trigger;
            return this;
        }

        public Builder filter(RuleFilter filter) {
            this.filter = filter;
            return this;
        }

        public Builder actions(List<RuleAction> actions) {
            this.actions = actions;
            return this;
        }

        public Builder limits(RuleLimits limits) {
            this.limits = limits;
            return this;
        }

        public AutomationRule build() {
            return new AutomationRule(this);
        }
    }
}
