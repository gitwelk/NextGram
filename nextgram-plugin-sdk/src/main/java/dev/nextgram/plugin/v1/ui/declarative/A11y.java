/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui.declarative;

public final class A11y {

    private final Role role;
    private final String label;
    private final String hint;
    private final String stateDescription;
    private final Boolean focusable;
    private final Integer focusOrder;

    private A11y(Builder builder) {
        this.role = builder.role;
        this.label = builder.label != null ? builder.label : "";
        this.hint = builder.hint != null ? builder.hint : "";
        this.stateDescription = builder.stateDescription != null ? builder.stateDescription : "";
        this.focusable = builder.focusable;
        this.focusOrder = builder.focusOrder;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Role role() {
        return role;
    }

    public String label() {
        return label;
    }

    public String hint() {
        return hint;
    }

    public String stateDescription() {
        return stateDescription;
    }

    public Boolean focusable() {
        return focusable;
    }

    public Integer focusOrder() {
        return focusOrder;
    }

    public static final class Builder {

        private Role role;
        private String label;
        private String hint;
        private String stateDescription;
        private Boolean focusable;
        private Integer focusOrder;

        private Builder() {
        }

        public Builder role(Role role) {
            this.role = role;
            return this;
        }

        public Builder label(String label) {
            this.label = label;
            return this;
        }

        public Builder hint(String hint) {
            this.hint = hint;
            return this;
        }

        public Builder stateDescription(String stateDescription) {
            this.stateDescription = stateDescription;
            return this;
        }

        public Builder focusable(boolean focusable) {
            this.focusable = focusable;
            return this;
        }

        public Builder focusOrder(int focusOrder) {
            this.focusOrder = focusOrder;
            return this;
        }

        public A11y build() {
            return new A11y(this);
        }
    }
}
