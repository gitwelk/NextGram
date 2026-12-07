/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Objects;

/**
 * Style and retention policy for retained deleted messages.
 */
public final class GhostConfig {

    public static final int MIN_OPACITY = 5;
    public static final int MAX_OPACITY = 100;
    public static final int MAX_RETENTION_DAYS = 3650;
    public static final long MAX_BYTES = 2L * 1024L * 1024L * 1024L;

    private final boolean enabled;
    private final int opacityPercent;
    private final GhostIcon icon;
    private final int retentionDays;
    private final long maxBytes;

    private GhostConfig(
            boolean enabled,
            int opacityPercent,
            GhostIcon icon,
            int retentionDays,
            long maxBytes
    ) {
        this.enabled = enabled;
        this.opacityPercent = opacityPercent;
        this.icon = icon;
        this.retentionDays = retentionDays;
        this.maxBytes = maxBytes;
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean enabled() {
        return enabled;
    }

    public int opacityPercent() {
        return opacityPercent;
    }

    public GhostIcon icon() {
        return icon;
    }

    public int retentionDays() {
        return retentionDays;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public static final class Builder {

        private boolean enabled;
        private int opacityPercent = 45;
        private GhostIcon icon = GhostIcon.CROSS;
        private int retentionDays = 30;
        private long maxBytes = 256L * 1024L * 1024L;

        private Builder() {
        }

        public Builder enabled(boolean value) {
            this.enabled = value;
            return this;
        }

        public Builder opacityPercent(int value) {
            this.opacityPercent = value;
            return this;
        }

        public Builder icon(GhostIcon value) {
            this.icon = value;
            return this;
        }

        public Builder retentionDays(int value) {
            this.retentionDays = value;
            return this;
        }

        public Builder maxBytes(long value) {
            this.maxBytes = value;
            return this;
        }

        public GhostConfig build() {
            int safeOpacity = Math.max(MIN_OPACITY, Math.min(MAX_OPACITY, opacityPercent));
            int safeRetention = Math.max(0, Math.min(MAX_RETENTION_DAYS, retentionDays));
            long safeBytes = Math.max(0, Math.min(MAX_BYTES, maxBytes));
            return new GhostConfig(
                    enabled,
                    safeOpacity,
                    icon != null ? icon : GhostIcon.CROSS,
                    safeRetention,
                    safeBytes);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GhostConfig)) {
            return false;
        }
        GhostConfig config = (GhostConfig) other;
        return enabled == config.enabled
                && opacityPercent == config.opacityPercent
                && icon == config.icon
                && retentionDays == config.retentionDays
                && maxBytes == config.maxBytes;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, opacityPercent, icon, retentionDays, maxBytes);
    }
}
