/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.Collections;

import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.v1.snapshots.UserSnapshot;

public final class TestFixtures {

    private TestFixtures() {
    }

    public static AccountSnapshot account(int id, String displayName) {
        return new AccountSnapshot(id, displayName, true);
    }

    public static UserSnapshot user(long id, String displayName, String username) {
        return new UserSnapshot(id, displayName, username, false);
    }

    public static DialogSnapshot dialog(int account, long dialogId, String title) {
        return new DialogSnapshot(account, dialogId, title, dialogId < 0, false, false);
    }

    public static MessageSnapshot message(int account, long dialogId, int messageId, long senderId, String text) {
        return new MessageSnapshot(
                account,
                dialogId,
                messageId,
                System.currentTimeMillis() / 1000L,
                senderId,
                "User " + senderId,
                false,
                MessageKind.TEXT,
                text,
                null,
                Collections.emptyList(),
                false,
                0
        );
    }
}
