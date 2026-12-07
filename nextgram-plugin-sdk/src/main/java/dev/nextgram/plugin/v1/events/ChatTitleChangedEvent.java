/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class ChatTitleChangedEvent implements Event {

    private static final int TITLE_MAX = 256;

    private final int account;
    private final long dialogId;
    private final String title;
    private final long timestamp;

    public ChatTitleChangedEvent(int account, long dialogId, String title, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.title = EventStrings.bounded(title, TITLE_MAX);
        this.timestamp = timestamp;
    }

    @Override
    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public String title() {
        return title;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
