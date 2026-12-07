/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class AutomationEvent implements Event {

    private static final int RULE_ID_MAX = 128;
    private static final int STATUS_MAX = 32;
    private static final int ERROR_CODE_MAX = 64;

    private final String ruleId;
    private final String status;
    private final String errorCode;
    private final long timestamp;

    public AutomationEvent(String ruleId, String status, String errorCode, long timestamp) {
        this.ruleId = EventStrings.bounded(ruleId, RULE_ID_MAX);
        this.status = EventStrings.bounded(status, STATUS_MAX);
        this.errorCode = EventStrings.boundedNullable(errorCode, ERROR_CODE_MAX);
        this.timestamp = timestamp;
    }

    public String ruleId() {
        return ruleId;
    }

    public String status() {
        return status;
    }

    public String errorCode() {
        return errorCode;
    }

    @Override
    public int account() {
        return -1;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
