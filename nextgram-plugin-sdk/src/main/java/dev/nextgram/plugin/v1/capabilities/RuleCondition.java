/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RuleCondition {

    private final ConditionOp op;
    private final String field;
    private final String value;
    private final List<RuleCondition> children;

    private RuleCondition(Builder builder) {
        this.op = builder.op != null ? builder.op : ConditionOp.ALL;
        this.field = builder.field != null ? builder.field : "";
        this.value = builder.value != null ? builder.value : "";
        this.children = immutableCopy(builder.children);
    }

    public static Builder builder() {
        return new Builder();
    }

    public ConditionOp op() {
        return op;
    }

    public String field() {
        return field;
    }

    public String value() {
        return value;
    }

    public List<RuleCondition> children() {
        return children;
    }

    private static List<RuleCondition> immutableCopy(List<RuleCondition> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(source));
    }

    public static final class Builder {

        private ConditionOp op;
        private String field;
        private String value;
        private List<RuleCondition> children;

        private Builder() {
        }

        public Builder op(ConditionOp op) {
            this.op = op;
            return this;
        }

        public Builder field(String field) {
            this.field = field;
            return this;
        }

        public Builder value(String value) {
            this.value = value;
            return this;
        }

        public Builder children(List<RuleCondition> children) {
            this.children = children;
            return this;
        }

        public RuleCondition build() {
            return new RuleCondition(this);
        }
    }
}
