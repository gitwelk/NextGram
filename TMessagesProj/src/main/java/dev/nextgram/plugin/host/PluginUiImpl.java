package dev.nextgram.plugin.host;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Looper;
import android.widget.Toast;

import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.LaunchActivity;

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
