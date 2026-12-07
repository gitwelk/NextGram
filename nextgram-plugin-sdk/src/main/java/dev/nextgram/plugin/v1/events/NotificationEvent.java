/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class NotificationEvent implements Event {

    private static final int TITLE_MAX = 256;
    private static final int TEXT_MAX = 512;

    private final int account;
    private final long dialogId;
    private final String title;
    private final String text;
    private final long timestamp;

    public NotificationEvent(int account, long dialogId, String title, String text, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.title = EventStrings.bounded(title, TITLE_MAX);
        this.text = EventStrings.bounded(text, TEXT_MAX);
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

    public String text() {
        return text;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
