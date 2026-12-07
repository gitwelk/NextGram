/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import dev.nextgram.plugin.v1.Event;

public final class MessageActionEvent implements Event {

    private final int account;
    private final long dialogId;
    private final int messageId;
    private final String pluginId;
    private final String actionId;
    private final String data;
    private final long timestamp;

    public MessageActionEvent(
            int account,
            long dialogId,
            int messageId,
            String pluginId,
            String actionId,
            String data,
            long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.messageId = messageId;
        this.pluginId = pluginId != null ? pluginId : "";
        this.actionId = actionId != null ? actionId : "";
        this.data = data != null ? data : "";
        this.timestamp = timestamp;
    }

    @Override
    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public int messageId() {
        return messageId;
    }

    public String pluginId() {
        return pluginId;
    }

    public String actionId() {
        return actionId;
    }

    public String data() {
        return data;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }
}
