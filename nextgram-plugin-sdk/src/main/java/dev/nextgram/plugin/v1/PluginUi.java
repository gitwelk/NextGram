package dev.nextgram.plugin.v1;

import dev.nextgram.plugin.v1.ui.DialogSpec;

import java.util.concurrent.CompletableFuture;

public interface PluginUi {

    void showToast(CharSequence text);

    void showBulletin(CharSequence text);

    void showDialog(DialogSpec spec);

    CompletableFuture<Boolean> showConfirm(DialogSpec spec);

    void copyToClipboard(CharSequence text);
}
