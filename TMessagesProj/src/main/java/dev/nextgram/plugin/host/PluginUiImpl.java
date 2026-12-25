package dev.nextgram.plugin.host;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.PluginUi;
import dev.nextgram.plugin.v1.WrongThreadException;
import dev.nextgram.plugin.v1.ui.DialogSpec;

public final class PluginUiImpl implements PluginUi {

    private final Context context;
    private final PluginPermissions permissions;

    public PluginUiImpl(Context context, PluginPermissions permissions) {
        this.context = context.getApplicationContext();
        this.permissions = permissions;
    }

    @Override
    public void showToast(CharSequence text) {
        ensureMainThread();
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showBulletin(CharSequence text) {
        ensureMainThread();
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showDialog(DialogSpec spec) {
        ensureMainThread();
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null) {
            Toast.makeText(context, spec.message(), Toast.LENGTH_LONG).show();
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        if (spec.title() != null) {
            builder.setTitle(spec.title());
        }
        if (spec.message() != null) {
            builder.setMessage(spec.message());
        }
        if (spec.positive() != null) {
            builder.setPositiveButton(spec.positive(), (dialog, which) -> {
                if (spec.onPositive() != null) {
                    spec.onPositive().run();
                }
            });
        }
        if (spec.negative() != null) {
            builder.setNegativeButton(spec.negative(), (dialog, which) -> {
                if (spec.onNegative() != null) {
                    spec.onNegative().run();
                }
            });
        }
        builder.show();
    }

    @Override
    public CompletableFuture<Boolean> showConfirm(DialogSpec spec) {
        ensureMainThread();
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null) {
            result.complete(false);
            return result;
        }
        AtomicBoolean answered = new AtomicBoolean();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        if (spec.title() != null) {
            builder.setTitle(spec.title());
        }
        if (spec.message() != null) {
            builder.setMessage(spec.message());
        }
        builder.setPositiveButton(spec.positive(), (dialog, which) -> {
            answered.set(true);
            result.complete(true);
            if (spec.onPositive() != null) {
                spec.onPositive().run();
            }
        });
        builder.setNegativeButton(spec.negative() != null ? spec.negative() : "Cancel", (dialog, which) -> {
            answered.set(true);
            result.complete(false);
            if (spec.onNegative() != null) {
                spec.onNegative().run();
            }
        });
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(d -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(false);
            }
        });
        dialog.show();
        return result;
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
        ensureMainThread();
        CompletableFuture<String> result = new CompletableFuture<>();
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null) {
            result.complete(null);
            return result;
        }
        EditText input = new EditText(activity);
        input.setSingleLine(false);
        if (initialValue != null) {
            input.setText(initialValue);
            input.setSelection(initialValue.length());
        }
        if (hint != null) {
            input.setHint(hint);
        }
        FrameLayout container = new FrameLayout(activity);
        int horizontal = AndroidUtilities.dp(20);
        int vertical = AndroidUtilities.dp(8);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(horizontal, vertical, horizontal, 0);
        container.addView(input, params);

        AtomicBoolean answered = new AtomicBoolean();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        if (title != null) {
            builder.setTitle(title);
        }
        if (message != null) {
            builder.setMessage(message);
        }
        builder.setView(container);
        builder.setPositiveButton(positiveLabel != null ? positiveLabel : "OK", (dialog, which) -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(input.getText() != null ? input.getText().toString() : "");
            }
        });
        builder.setNegativeButton(negativeLabel != null ? negativeLabel : "Cancel", (dialog, which) -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(null);
            }
        });
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(ignored -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(null);
            }
        });
        dialog.show();
        return result;
    }

    @Override
    public CompletableFuture<Integer> showSingleChoiceDialog(
            CharSequence title,
            List<CharSequence> options,
            int selectedIndex
    ) {
        ensureMainThread();
        CompletableFuture<Integer> result = new CompletableFuture<>();
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null || options == null || options.isEmpty()) {
            result.complete(-1);
            return result;
        }
        AtomicBoolean answered = new AtomicBoolean();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        if (title != null) {
            builder.setTitle(title);
        }
        builder.setItems(options.toArray(new CharSequence[0]), (dialog, which) -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(which);
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(-1);
            }
        });
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(ignored -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(-1);
            }
        });
        dialog.show();
        return result;
    }

    @Override
    public CompletableFuture<Long> pickChat(int account, CharSequence title) {
        ensureMainThread();
        permissions.require(Permissions.CHATS_READ);
        CompletableFuture<Long> result = new CompletableFuture<>();
        LaunchActivity activity = LaunchActivity.instance;
        if (activity == null || !UserConfig.isValidAccount(account)) {
            result.complete(0L);
            return result;
        }
        List<TLRPC.Dialog> source = MessagesController.getInstance(account).getDialogs(0);
        List<Long> ids = new ArrayList<>();
        List<CharSequence> names = new ArrayList<>();
        for (TLRPC.Dialog dialog : source) {
            if (ids.size() >= 50) {
                break;
            }
            long dialogId = dialog.id;
            if (dialogId == 0
                    || DialogObject.isEncryptedDialog(dialogId)
                    || DialogObject.isFolderDialogId(dialogId)) {
                continue;
            }
            if (MessagesController.getInstance(account).getUserOrChat(dialogId) == null) {
                continue;
            }
            ids.add(dialogId);
            names.add(DialogObject.getName(account, dialogId));
        }
        if (ids.isEmpty()) {
            result.complete(0L);
            return result;
        }
        AtomicBoolean answered = new AtomicBoolean();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        if (title != null) {
            builder.setTitle(title);
        }
        builder.setItems(names.toArray(new CharSequence[0]), (dialog, which) -> {
            answered.set(true);
            result.complete(ids.get(which));
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            answered.set(true);
            result.complete(0L);
        });
        AlertDialog dialog = builder.create();
        dialog.setOnDismissListener(ignored -> {
            if (answered.compareAndSet(false, true)) {
                result.complete(0L);
            }
        });
        dialog.show();
        return result;
    }

    @Override
    public void copyToClipboard(CharSequence text) {
        ensureMainThread();
        permissions.require(Permissions.CLIPBOARD_WRITE);
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("NextGram", text));
        }
    }

    private static void ensureMainThread() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            throw new WrongThreadException("Plugin UI must be used on the main thread");
        }
    }
}
