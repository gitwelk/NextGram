/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class RuleRunResult {

    private final boolean ran;
    private final int actionsRun;
    private final String errorCode;
    private final long completedAt;

    public RuleRunResult(boolean ran, int actionsRun, String errorCode, long completedAt) {
        this.ran = ran;
        this.actionsRun = actionsRun;
        this.errorCode = errorCode != null ? errorCode : "";
        this.completedAt = completedAt;
    }

    public boolean ran() {
        return ran;
    }

    public int actionsRun() {
        return actionsRun;
    }

    public String errorCode() {
        return errorCode;
    }

    public long completedAt() {
        return completedAt;
    }
}
