/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.ui.DialogSpec;

public final class FakePluginUi implements PluginUi {

    private final List<String> toasts = new ArrayList<>();
    private final List<String> bulletins = new ArrayList<>();
    private final List<DialogSpec> dialogs = new ArrayList<>();
    private final List<String> copiedTexts = new ArrayList<>();
    private boolean nextConfirmResult = true;
    private String nextInputResult;
    private int nextChoiceResult = -1;
    private long nextPickedChat;

    public List<String> toasts() {
        return Collections.unmodifiableList(toasts);
    }

    public List<String> bulletins() {
        return Collections.unmodifiableList(bulletins);
    }

    public List<DialogSpec> dialogs() {
        return Collections.unmodifiableList(dialogs);
    }

    public List<String> copiedTexts() {
        return Collections.unmodifiableList(copiedTexts);
    }

    public void setNextConfirmResult(boolean result) {
        this.nextConfirmResult = result;
    }

    public void setNextInputResult(String result) {
        this.nextInputResult = result;
    }

    public void setNextChoiceResult(int result) {
        this.nextChoiceResult = result;
    }

    public void setNextPickedChat(long dialogId) {
        this.nextPickedChat = dialogId;
    }

    @Override
    public void showToast(CharSequence text) {
        toasts.add(text != null ? text.toString() : "");
    }

    @Override
    public void showBulletin(CharSequence text) {
        bulletins.add(text != null ? text.toString() : "");
    }

    @Override
    public void showDialog(DialogSpec spec) {
        dialogs.add(spec);
    }

    @Override
    public CompletableFuture<Boolean> showConfirm(DialogSpec spec) {
        dialogs.add(spec);
        return CompletableFuture.completedFuture(nextConfirmResult);
    }

    @Override
    public CompletableFuture<String> showInputDialog(
            CharSequence title,
            CharSequence message,
            CharSequence initialValue,
            CharSequence hint,
            CharSequence positiveLabel,
            CharSequence negativeLabel
    ) {
        return CompletableFuture.completedFuture(nextInputResult);
    }

    @Override
    public CompletableFuture<Integer> showSingleChoiceDialog(
            CharSequence title,
            List<CharSequence> options,
            int selectedIndex
    ) {
        return CompletableFuture.completedFuture(nextChoiceResult);
    }

    @Override
    public CompletableFuture<Long> pickChat(int account, CharSequence title) {
        return CompletableFuture.completedFuture(nextPickedChat);
    }

    @Override
    public void copyToClipboard(CharSequence text) {
        copiedTexts.add(text != null ? text.toString() : "");
    }
}
