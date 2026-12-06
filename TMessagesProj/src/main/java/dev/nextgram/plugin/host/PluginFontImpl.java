package dev.nextgram.plugin.host;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.telegram.messenger.AndroidUtilities;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.FontHost;

public final class PluginFontImpl implements FontHost {

    private static final Object ACTIVE_LOCK = new Object();
    private static String activeOwner;
    private static Typeface activeTypeface;
    private static long generation;

    private final Context appContext;
    private final String pluginId;
    private final String ownerToken;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final File storageDir;
    private final File fontFile;
    private final ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public PluginFontImpl(
            Context appContext,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this.appContext = appContext.getApplicationContext();
        this.pluginId = pluginId;
        this.ownerToken = pluginId + "#" + Integer.toHexString(System.identityHashCode(this));
        this.permissions = permissions;
        this.audit = audit;
        this.storageDir = new File(new File(new File(this.appContext.getNoBackupFilesDir(), "plugins/data"), pluginId), "font");
        this.fontFile = new File(storageDir, "font.ttf");
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-font-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<Void> applyFromUri(String contentUri) {
        String error = permissionError("font.apply");
        if (error == null && !permissions.isGranted(Permissions.MEDIA_READ)) {
            audit("font.apply", "E_PERMISSION");
            error = "E_PERMISSION: Permission is required: media.read";
        }
        if (error == null && (contentUri == null || contentUri.isBlank())) {
            error = "E_INVALID_ARGUMENT: Font file is required";
        }
        if (error != null) {
            return failed("font.apply", error);
        }
        long expectedGeneration = generation();
        return run("font.apply", () -> {
            File temp = new File(storageDir, "font.tmp");
            try {
                copyToFile(contentUri, temp);
                Typeface typeface = load(temp);
                File backup = new File(storageDir, "font.old");
                backup.delete();
                if (fontFile.isFile() && !fontFile.renameTo(backup)) {
                    throw new IllegalStateException("E_IO: Font file cannot be replaced");
                }
                if (!temp.renameTo(fontFile)) {
                    backup.renameTo(fontFile);
                    throw new IllegalStateException("E_IO: Font file cannot be stored");
                }
                backup.delete();
                publish(typeface, expectedGeneration);
            } finally {
                temp.delete();
            }
        });
    }

    @Override
    public CompletableFuture<Void> restore() {
        String error = permissionError("font.restore");
        if (error == null && !fontFile.isFile()) {
            error = "E_INVALID_ARGUMENT: Stored font is missing";
        }
        if (error != null) {
            return failed("font.restore", error);
        }
        long expectedGeneration = generation();
        return run("font.restore", () -> publish(load(fontFile), expectedGeneration));
    }

    @Override
    public void clear() {
        if (closed.get()) {
            return;
        }
        if (!permissions.isGranted(Permissions.UI_RESOURCES)) {
            audit("font.clear", "E_PERMISSION");
            return;
        }
        try {
            executor.execute(() -> {
                fontFile.delete();
                new File(storageDir, "font.tmp").delete();
                new File(storageDir, "font.old").delete();
                mainHandler.post(() -> clearApplied(ownerToken));
                audit("font.clear", "ok");
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    @Override
    public boolean hasStoredFont() {
        return !closed.get() && fontFile.isFile();
    }

    void reset() {
        if (closed.get()) {
            return;
        }
        mainHandler.post(() -> clearApplied(ownerToken));
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        for (CompletableFuture<?> future : pending) {
            future.completeExceptionally(new IllegalStateException("E_UNSUPPORTED: Plugin is unloaded"));
        }
        pending.clear();
        executor.shutdownNow();
        mainHandler.post(() -> clearApplied(ownerToken));
    }

    static void resetAll() {
        synchronized (ACTIVE_LOCK) {
            generation++;
            activeOwner = null;
            activeTypeface = null;
        }
        publishFonts(null);
    }

    private CompletableFuture<Void> run(String action, Runnable task) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        pending.add(future);
        if (closed.get()) {
            pending.remove(future);
            future.completeExceptionally(new IllegalStateException("E_UNSUPPORTED: Plugin is unloaded"));
            return future;
        }
        try {
            executor.execute(() -> {
                try {
                    task.run();
                    mainHandler.post(() -> {
                        try {
                            if (closed.get()) {
                                future.completeExceptionally(new IllegalStateException("E_UNSUPPORTED: Plugin is unloaded"));
                                return;
                            }
                            audit(action, "ok");
                            future.complete(null);
                        } finally {
                            pending.remove(future);
                        }
                    });
                } catch (RuntimeException error) {
                    audit(action, errorCode(error));
                    future.completeExceptionally(error);
                    pending.remove(future);
                }
            });
        } catch (RejectedExecutionException error) {
            pending.remove(future);
            future.completeExceptionally(new IllegalStateException("E_UNSUPPORTED: Plugin is unloaded"));
        }
        return future;
    }

    private void publish(Typeface typeface, long expectedGeneration) {
        mainHandler.post(() -> {
            if (closed.get()) {
                return;
            }
            synchronized (ACTIVE_LOCK) {
                if (generation != expectedGeneration) {
                    return;
                }
                activeOwner = ownerToken;
                activeTypeface = typeface;
            }
            publishFonts(typeface);
        });
    }

    private static long generation() {
        synchronized (ACTIVE_LOCK) {
            return generation;
        }
    }

    private static void publishFonts(Typeface base) {
        Typeface medium = base != null ? Typeface.create(base, Typeface.NORMAL) : null;
        Typeface bold = base != null ? Typeface.create(base, Typeface.BOLD) : null;
        Typeface italic = base != null ? Typeface.create(base, Typeface.ITALIC) : null;
        AndroidUtilities.runOnUIThread(() -> {
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_REGULAR, base);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_MEDIUM, medium);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_BOLD, bold);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_ITALIC, italic);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_MONO, base);
            AndroidUtilities.setPluginFont(AndroidUtilities.PLUGIN_FONT_CODE, base);
        });
    }

    private static void clearApplied(String ownerToken) {
        synchronized (ACTIVE_LOCK) {
            if (!ownerToken.equals(activeOwner)) {
                return;
            }
            activeOwner = null;
            if (activeTypeface != null
                    && AndroidUtilities.getPluginFont(AndroidUtilities.PLUGIN_FONT_REGULAR) != activeTypeface) {
                activeTypeface = null;
                return;
            }
            activeTypeface = null;
        }
        publishFonts(null);
    }

    private static Typeface load(File file) {
        try {
            Typeface typeface = Typeface.createFromFile(file);
            if (typeface == null) {
                throw new IllegalStateException("E_INVALID_ARGUMENT: Font file is unreadable");
            }
            return typeface;
        } catch (RuntimeException error) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: Font file is unreadable", error);
        }
    }

    private void copyToFile(String contentUri, File target) {
        if (!storageDir.exists() && !storageDir.mkdirs()) {
            throw new IllegalStateException("E_IO: Font storage is unavailable");
        }
        try (InputStream input = open(contentUri);
             FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) > 0) {
                total += read;
                if (total > MAX_FONT_BYTES) {
                    throw new IllegalStateException("E_INVALID_ARGUMENT: Font exceeds 8 MB");
                }
                output.write(buffer, 0, read);
            }
            if (total <= 0) {
                throw new IllegalStateException("E_INVALID_ARGUMENT: Font file is empty");
            }
        } catch (IOException error) {
            throw new IllegalStateException("E_IO: Font file cannot be read", error);
        }
        if (!isFont(target)) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: Unsupported font format");
        }
    }

    private InputStream open(String contentUri) throws IOException {
        Uri uri = Uri.parse(contentUri);
        String scheme = uri.getScheme();
        if (scheme == null || "file".equalsIgnoreCase(scheme)) {
            String path = scheme == null ? contentUri : uri.getPath();
            if (path == null || path.isBlank()) {
                throw new IOException("Font path is invalid");
            }
            return new FileInputStream(path);
        }
        ContentResolver resolver = appContext.getContentResolver();
        InputStream input = resolver.openInputStream(uri);
        if (input == null) {
            throw new IOException("Font file cannot be opened");
        }
        return input;
    }

    private static boolean isFont(File file) {
        try (InputStream input = new FileInputStream(file)) {
            byte[] header = new byte[4];
            int read = input.read(header);
            if (read < 4) {
                return false;
            }
            if (header[0] == 0 && header[1] == 1 && header[2] == 0 && header[3] == 0) {
                return true;
            }
            String tag = new String(header, StandardCharsets.ISO_8859_1);
            return "OTTO".equals(tag) || "true".equals(tag) || "ttcf".equals(tag);
        } catch (IOException error) {
            return false;
        }
    }

    private String permissionError(String action) {
        if (closed.get()) {
            return "E_UNSUPPORTED: Plugin is unloaded";
        }
        if (!permissions.isGranted(Permissions.UI_RESOURCES)) {
            audit(action, "E_PERMISSION");
            return "E_PERMISSION: Permission is required: ui.resources";
        }
        return null;
    }

    private static String errorCode(RuntimeException error) {
        String message = error.getMessage();
        if (message == null) {
            return "E_IO";
        }
        int colon = message.indexOf(':');
        return colon > 0 ? message.substring(0, colon) : "E_IO";
    }

    private CompletableFuture<Void> failed(String action, String fullError) {
        audit(action, fullError.substring(0, fullError.indexOf(':')));
        CompletableFuture<Void> future = new CompletableFuture<>();
        future.completeExceptionally(new IllegalStateException(fullError));
        return future;
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(pluginId, action, -1, 0, 0, new int[0], result, System.currentTimeMillis());
    }
}
