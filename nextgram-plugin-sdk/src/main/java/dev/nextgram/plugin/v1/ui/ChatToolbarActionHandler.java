/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.ui;

import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public interface ChatToolbarActionHandler {

    void handle(ChatToolbarActionContext context, DialogSnapshot dialog);
}
