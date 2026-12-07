/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class RuleStatus {

    private final String id;
    private final boolean enabled;
    private final long lastRunAt;
    private final long nextRunAt;
    private final String lastError;
    private final int runsToday;

    public RuleStatus(
            String id,
            boolean enabled,
            long lastRunAt,
            long nextRunAt,
            String lastError,
            int runsToday
    ) {
        this.id = id != null ? id : "";
        this.enabled = enabled;
        this.lastRunAt = lastRunAt;
        this.nextRunAt = nextRunAt;
        this.lastError = lastError != null ? lastError : "";
        this.runsToday = runsToday;
    }

    public String id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public long lastRunAt() {
        return lastRunAt;
    }

    public long nextRunAt() {
        return nextRunAt;
    }

    public String lastError() {
        return lastError;
    }

    public int runsToday() {
        return runsToday;
    }
}
