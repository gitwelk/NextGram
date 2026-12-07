/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.capabilities;

public final class NotificationSnapshot {

    private final int id;
    private final int account;
    private final long dialogId;
    private final String title;
    private final String text;
    private final String channelId;
    private final long postedAt;

    public NotificationSnapshot(
            int id,
            int account,
            long dialogId,
            String title,
            String text,
            String channelId,
            long postedAt
    ) {
        this.id = id;
        this.account = account;
        this.dialogId = dialogId;
        this.title = title != null ? title : "";
        this.text = text != null ? text : "";
        this.channelId = channelId != null ? channelId : "";
        this.postedAt = postedAt;
    }

    public int id() {
        return id;
    }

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

    public String channelId() {
        return channelId;
    }

    public long postedAt() {
        return postedAt;
    }
}
