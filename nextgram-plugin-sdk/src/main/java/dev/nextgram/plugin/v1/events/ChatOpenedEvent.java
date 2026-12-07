/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public final class ChatOpenedEvent implements Event {

    private final DialogSnapshot dialog;
    private final long timestamp;

    public ChatOpenedEvent(DialogSnapshot dialog, long timestamp) {
        this.dialog = dialog;
        this.timestamp = timestamp;
    }

    public DialogSnapshot dialog() {
        return dialog;
    }

    @Override
    public int account() {
        return dialog.account();
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
