package dev.nextgram.plugin.host;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.telegram.ui.LaunchActivity;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import dev.nextgram.plugin.v1.Clipboard;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;

public final class PluginClipboardImpl implements Clipboard {

    interface Backend {

        String readText();

        void writeText(String text);
    }

    interface Focus {

        boolean isAvailable();
    }

    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final Backend backend;
    private final Focus focus;
    private final Executor mainExecutor;

    public PluginClipboardImpl(
            Context context,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(pluginId, permissions, audit,
                new AndroidBackend(context.getApplicationContext()),
                new AndroidFocus(),
                new MainThreadExecutor());
    }

    PluginClipboardImpl(
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            Backend backend,
            Focus focus,
            Executor mainExecutor
    ) {
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.backend = backend;
        this.focus = focus;
        this.mainExecutor = mainExecutor;
    }

    @Override
    public CompletableFuture<String> read() {
        if (!permissions.isGranted(Permissions.CLIPBOARD_READ)) {
            return failed("E_PERMISSION", "Permission is required: clipboard.read");
        }
        CompletableFuture<String> future = new CompletableFuture<>();
        mainExecutor.execute(() -> {
            if (!focus.isAvailable()) {
                audit("clipboard.read", "E_UNSUPPORTED");
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Clipboard is available only while NextGram is in the foreground"));
                return;
            }
            try {
                String text = backend.readText();
                if (text == null) {
                    text = "";
                }
                if (text.length() > MAX_TEXT_LENGTH) {
                    audit("clipboard.read", "E_INVALID_ARGUMENT");
                    future.completeExceptionally(new PluginFormatException(
                            "E_INVALID_ARGUMENT", "Clipboard text exceeds 64 KB"));
                    return;
                }
                audit("clipboard.read", "ok");
                future.complete(text);
            } catch (RuntimeException error) {
                audit("clipboard.read", "E_UNSUPPORTED");
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Clipboard text is unavailable", error));
            }
        });
        return future;
    }

    @Override
    public CompletableFuture<Void> write(String text) {
        if (!permissions.isGranted(Permissions.CLIPBOARD_WRITE)) {
            return failed("E_PERMISSION", "Permission is required: clipboard.write");
        }
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            return failed("E_INVALID_ARGUMENT", "Clipboard text exceeds 64 KB");
        }
        String value = text != null ? text : "";
        CompletableFuture<Void> future = new CompletableFuture<>();
        mainExecutor.execute(() -> {
            if (!focus.isAvailable()) {
                audit("clipboard.write", "E_UNSUPPORTED");
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Clipboard is available only while NextGram is in the foreground"));
                return;
            }
            try {
                backend.writeText(value);
                audit("clipboard.write", "ok");
                future.complete(null);
            } catch (RuntimeException error) {
                audit("clipboard.write", "E_UNSUPPORTED");
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Clipboard cannot be updated", error));
            }
        });
        return future;
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }

    private static final class MainThreadExecutor implements Executor {

        private final Handler handler = new Handler(Looper.getMainLooper());

        @Override
        public void execute(Runnable command) {
            handler.post(command);
        }
    }

    private static final class AndroidFocus implements Focus {

        @Override
        public boolean isAvailable() {
            LaunchActivity activity = LaunchActivity.instance;
            if (activity == null || activity.getWindow() == null) {
                return false;
            }
            return activity.getWindow().getDecorView().hasWindowFocus();
        }
    }

    private static final class AndroidBackend implements Backend {

        private final Context context;

        AndroidBackend(Context context) {
            this.context = context;
        }

        @Override
        public String readText() {
            ClipboardManager clipboard = (ClipboardManager)
                    context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null || !clipboard.hasPrimaryClip()) {
                return "";
            }
            ClipData clip = clipboard.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return "";
            }
            ClipDescription description = clip.getDescription();
            if (description != null
                    && !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN)
                    && !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)) {
                throw new IllegalStateException("Clipboard does not contain text");
            }
            CharSequence text = clip.getItemAt(0).coerceToText(context);
            return text != null ? text.toString() : "";
        }

        @Override
        public void writeText(String text) {
            ClipboardManager clipboard = (ClipboardManager)
                    context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) {
                throw new IllegalStateException("Clipboard is unavailable");
            }
            clipboard.setPrimaryClip(ClipData.newPlainText("NextGram", text));
        }
    }
}
