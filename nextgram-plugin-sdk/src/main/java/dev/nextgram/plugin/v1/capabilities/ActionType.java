/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public enum ActionType {
    SEND_TEXT,
    SEND_MEDIA,
    DELETE,
    DELETE_FOR_ALL,
    FORWARD,
    REACT,
    NOTIFY,
    CALL_HANDLER
}
