/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.Event;

public final class MessageReadEvent implements Event {

    private static final int IDS_MAX = 100;

    private final int account;
    private final long dialogId;
    private final List<Integer> messageIds;
    private final long timestamp;

    public MessageReadEvent(int account, long dialogId, List<Integer> messageIds, long timestamp) {
        this.account = account;
        this.dialogId = dialogId;
        this.messageIds = bounded(messageIds);
        this.timestamp = timestamp;
    }

    @Override
    public int account() {
        return account;
    }

    public long dialogId() {
        return dialogId;
    }

    public List<Integer> messageIds() {
        return messageIds;
    }

    @Override
    public long timestamp() {
        return timestamp;
    }

    private static List<Integer> bounded(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Integer> copy = new ArrayList<>(Math.min(ids.size(), IDS_MAX));
        for (Integer id : ids) {
            if (id != null && copy.size() < IDS_MAX) {
                copy.add(id);
            }
        }
        return Collections.unmodifiableList(copy);
    }
}
