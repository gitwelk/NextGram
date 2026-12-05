package dev.nextgram.plugin.host;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.host.WallpaperHost;

public final class PluginWallpaperImpl implements WallpaperHost {

    private static final long MAX_SOURCE_BYTES = 16L * 1024 * 1024;
    private static final int MAX_DECODE_EDGE = 2048;

    private final Context appContext;
    private final String pluginId;
    private final String ownerToken;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final File storageDir;
    private final File imageFile;
    private final ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Set<CompletableFuture<?>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile int blur = DEFAULT_BLUR;

    public PluginWallpaperImpl(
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
        this.storageDir = new File(new File(new File(this.appContext.getNoBackupFilesDir(), "plugins/data"), pluginId), "wallpaper");
        this.imageFile = new File(storageDir, "wallpaper.img");
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-wallpaper-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public CompletableFuture<Void> applyFromUri(String contentUri, int blur) {
        String error = permissionError("wallpaper.apply");
        if (error == null) {
            error = blurError(blur);
        }
        if (error == null && (contentUri == null || contentUri.isBlank())) {
            error = "E_INVALID_ARGUMENT: Wallpaper image is required";
        }
        if (error != null) {
            return failed("wallpaper.apply", error);
        }
        return applyInternal(blur, "wallpaper.apply", () -> {
            File temp = new File(storageDir, "wallpaper.tmp");
            try {
                copyToFile(contentUri, temp);
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(temp.getAbsolutePath(), bounds);
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    throw new IllegalStateException("E_INVALID_ARGUMENT: Wallpaper image is unreadable");
                }
                imageFile.delete();
                if (!temp.renameTo(imageFile)) {
                    throw new IllegalStateException("E_IO: Wallpaper file cannot be stored");
                }
            } finally {
                temp.delete();
            }
        });
    }

    @Override
    public CompletableFuture<Void> restore(int blur) {
        String error = permissionError("wallpaper.restore");
        if (error == null) {
            error = blurError(blur);
        }
        if (error == null && !imageFile.isFile()) {
            error = "E_INVALID_ARGUMENT: Stored wallpaper is missing";
        }
        if (error != null) {
            return failed("wallpaper.restore", error);
        }
        return applyInternal(blur, "wallpaper.restore", null);
    }

    @Override
    public CompletableFuture<Void> setBlur(int blur) {
        String error = permissionError("wallpaper.blur");
        if (error == null) {
            error = blurError(blur);
        }
        if (error == null && !imageFile.isFile()) {
            error = "E_INVALID_ARGUMENT: Stored wallpaper is missing";
        }
        if (error != null) {
            return failed("wallpaper.blur", error);
        }
        return applyInternal(blur, "wallpaper.blur", null);
    }

    @Override
    public void clear() {
        if (closed.get()) {
            return;
        }
        if (!permissions.isGranted(Permissions.UI_RESOURCES)) {
            audit("wallpaper.clear", "E_PERMISSION");
            return;
        }
        try {
            executor.execute(() -> {
                imageFile.delete();
                new File(storageDir, "wallpaper.tmp").delete();
                blur = DEFAULT_BLUR;
                mainHandler.post(() -> Theme.clearPluginWallpaper(ownerToken));
                audit("wallpaper.clear", "ok");
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    void reset() {
        if (closed.get()) {
            return;
        }
        try {
            executor.execute(() -> {
                imageFile.delete();
                new File(storageDir, "wallpaper.tmp").delete();
                blur = DEFAULT_BLUR;
                mainHandler.post(() -> Theme.clearPluginWallpaper(ownerToken));
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    @Override
    public boolean hasStoredWallpaper() {
        return imageFile.isFile();
    }

    @Override
    public int blur() {
        return blur;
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
        mainHandler.post(() -> Theme.clearPluginWallpaper(ownerToken));
    }

    private CompletableFuture<Void> applyInternal(int blur, String action, Runnable prepare) {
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
                    if (prepare != null) {
                        prepare.run();
                    }
                    int effectiveBlur = Math.max(MIN_BLUR, Math.min(MAX_BLUR, blur));
                    Bitmap bitmap = decodeBlurred(effectiveBlur);
                    Drawable drawable = new BitmapDrawable(appContext.getResources(), bitmap);
                    mainHandler.post(() -> {
                        try {
                            if (closed.get()) {
                                bitmap.recycle();
                                future.completeExceptionally(new IllegalStateException("E_UNSUPPORTED: Plugin is unloaded"));
                                return;
                            }
                            Theme.setPluginWallpaper(drawable, ownerToken);
                            this.blur = effectiveBlur;
                            audit(action, "ok");
                            future.complete(null);
                        } catch (RuntimeException error) {
                            audit(action, "E_IO");
                            future.completeExceptionally(error);
                        } finally {
                            pending.remove(future);
                        }
                    });
                } catch (RuntimeException error) {
                    audit(action, "E_IO");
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

    private Bitmap decodeBlurred(int blur) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(imageFile.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: Wallpaper image is unreadable");
        }
        int sample = 1;
        while (bounds.outWidth / sample > MAX_DECODE_EDGE
                || bounds.outHeight / sample > MAX_DECODE_EDGE) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        options.inMutable = true;
        Bitmap bitmap = BitmapFactory.decodeFile(imageFile.getAbsolutePath(), options);
        if (bitmap == null) {
            throw new IllegalStateException("E_INVALID_ARGUMENT: Wallpaper image is unreadable");
        }
        int radius = Math.min(blur, Math.max(1, Math.min(bitmap.getWidth(), bitmap.getHeight()) / 2));
        Utilities.stackBlurBitmap(bitmap, radius);
        return bitmap;
    }

    private void copyToFile(String contentUri, File target) {
        if (!storageDir.exists() && !storageDir.mkdirs()) {
            throw new IllegalStateException("E_IO: Wallpaper storage is unavailable");
        }
        try (InputStream input = open(contentUri);
             FileOutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) > 0) {
                total += read;
                if (total > MAX_SOURCE_BYTES) {
                    throw new IllegalStateException("E_INVALID_ARGUMENT: Wallpaper exceeds 16 MB");
                }
                output.write(buffer, 0, read);
            }
            if (total <= 0) {
                throw new IllegalStateException("E_INVALID_ARGUMENT: Wallpaper is empty");
            }
        } catch (IOException error) {
            throw new IllegalStateException("E_IO: Wallpaper cannot be read", error);
        }
    }

    private InputStream open(String contentUri) throws IOException {
        Uri uri = Uri.parse(contentUri);
        String scheme = uri.getScheme();
        if (scheme == null || "file".equalsIgnoreCase(scheme)) {
            String path = scheme == null ? contentUri : uri.getPath();
            if (path == null || path.isBlank()) {
                throw new IOException("Wallpaper path is invalid");
            }
            return new FileInputStream(path);
        }
        ContentResolver resolver = appContext.getContentResolver();
        InputStream input = resolver.openInputStream(uri);
        if (input == null) {
            throw new IOException("Wallpaper cannot be opened");
        }
        return input;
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

    private static String blurError(int blur) {
        if (blur < MIN_BLUR || blur > MAX_BLUR) {
            return "E_INVALID_ARGUMENT: Wallpaper blur must be between " + MIN_BLUR + " and " + MAX_BLUR;
        }
        return null;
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
