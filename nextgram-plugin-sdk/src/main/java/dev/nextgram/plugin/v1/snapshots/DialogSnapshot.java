/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.snapshots;

public final class DialogSnapshot {

    private final int account;
    private final long dialogId;
    private final String title;
    private final boolean group;
    private final boolean channel;
    private final boolean secret;

    public DialogSnapshot(int account, long dialogId, String title, boolean group, boolean channel, boolean secret) {
        this.account = account;
        this.dialogId = dialogId;
        this.title = title != null ? title : "";
        this.group = group;
        this.channel = channel;
        this.secret = secret;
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

    public boolean group() {
        return group;
    }

    public boolean channel() {
        return channel;
    }

    public boolean secret() {
        return secret;
    }
}
