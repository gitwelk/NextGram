/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public enum TriggerType {
    MESSAGE_RECEIVED,
    MESSAGE_SENT,
    MESSAGE_EDITED,
    MESSAGE_DELETED,
    MEMBER_JOINED,
    MEMBER_LEFT,
    MEMBER_BANNED,
    SCHEDULE,
    MANUAL
}
