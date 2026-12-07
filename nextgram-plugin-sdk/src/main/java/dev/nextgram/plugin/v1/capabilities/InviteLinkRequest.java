/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class InviteLinkRequest {

    private final String title;
    private final long expireDate;
    private final int usageLimit;
    private final boolean requestNeeded;

    private InviteLinkRequest(Builder builder) {
        this.title = builder.title != null ? builder.title : "";
        this.expireDate = builder.expireDate;
        this.usageLimit = builder.usageLimit;
        this.requestNeeded = builder.requestNeeded;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String title() {
        return title;
    }

    public long expireDate() {
        return expireDate;
    }

    public int usageLimit() {
        return usageLimit;
    }

    public boolean requestNeeded() {
        return requestNeeded;
    }

    public static final class Builder {

        private String title;
        private long expireDate;
        private int usageLimit;
        private boolean requestNeeded;

        private Builder() {
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder expireDate(long expireDate) {
            this.expireDate = expireDate;
            return this;
        }

        public Builder usageLimit(int usageLimit) {
            this.usageLimit = usageLimit;
            return this;
        }

        public Builder requestNeeded(boolean requestNeeded) {
            this.requestNeeded = requestNeeded;
            return this;
        }

        public InviteLinkRequest build() {
            return new InviteLinkRequest(this);
        }
    }
}
