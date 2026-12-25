/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import dev.nextgram.plugin.v1.ui.DialogSpec;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface PluginUi {

    void showToast(CharSequence text);

    void showBulletin(CharSequence text);

    void showDialog(DialogSpec spec);

    CompletableFuture<Boolean> showConfirm(DialogSpec spec);

    CompletableFuture<String> showInputDialog(
            CharSequence title,
            CharSequence message,
            CharSequence initialValue,
            CharSequence hint,
            CharSequence positiveLabel,
            CharSequence negativeLabel
    );

    CompletableFuture<Integer> showSingleChoiceDialog(
            CharSequence title,
            List<CharSequence> options,
            int selectedIndex
    );

    CompletableFuture<Long> pickChat(int account, CharSequence title);

    void copyToClipboard(CharSequence text);
}
