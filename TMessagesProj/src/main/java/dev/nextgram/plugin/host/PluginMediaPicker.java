package dev.nextgram.plugin.host;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.PickFileRequest;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import org.telegram.ui.PluginMediaActivity;

final class PluginMediaPicker implements PluginMediaImpl.Picker, AutoCloseable {

    private static final long DEFAULT_MAX_BYTES = 16L * 1024 * 1024;
    private static final long MAX_BYTES = 32L * 1024 * 1024;

    private final Context context;
    private final String pluginId;
    private final Set<File> picked = ConcurrentHashMap.newKeySet();

    PluginMediaPicker(Context context, String pluginId) {
        this.context = context.getApplicationContext();
        this.pluginId = pluginId;
    }

    @Override
    public CompletableFuture<PickedFile> pick(PickFileRequest request) {
        CompletableFuture<PickedFile> future = new CompletableFuture<>();
        try {
            File directory = cacheDir();
            PluginMediaCache.cleanup(directory);
            File output = new File(directory, "pick-" + System.currentTimeMillis() + ".bin");
            long maxBytes = request.maxBytes() > 0
                    ? Math.min(request.maxBytes(), MAX_BYTES)
                    : DEFAULT_MAX_BYTES;
            String[] mimeTypes = mimeTypes(request);
            PluginMediaActivity.pickFile(context, pluginId, output, maxBytes, mimeTypes)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            output.delete();
                            future.completeExceptionally(new PluginFormatException(
                                    "E_UNSUPPORTED", "File picker cannot be opened", error));
                            return;
                        }
                        if (result == null || result.cancelled) {
                            output.delete();
                            future.completeExceptionally(new PluginFormatException(
                                    "E_CANCELLED", "File picking was cancelled"));
                            return;
                        }
                        if (result.errorCode != null) {
                            output.delete();
                            future.completeExceptionally(new PluginFormatException(
                                    result.errorCode,
                                    result.errorMessage != null
                                            ? result.errorMessage
                                            : "File picking failed"));
                            return;
                        }
                        picked.add(output);
                        future.complete(new PickedFile(
                                result.contentUri,
                                result.displayName,
                                result.mimeType,
                                result.size));
                    });
        } catch (RuntimeException error) {
            future.completeExceptionally(new PluginFormatException(
                    "E_UNSUPPORTED", "Plugin cache is unavailable", error));
        }
        return future;
    }

    @Override
    public void close() {
        for (File file : new ArrayList<>(picked)) {
            file.delete();
        }
        picked.clear();
    }

    private static String[] mimeTypes(PickFileRequest request) {
        String[] requested = request.mimeTypes();
        if (requested.length > 0) {
            return requested;
        }
        MediaKind kind = request.kind();
        if (kind == MediaKind.PHOTO || kind == MediaKind.STICKER) {
            return new String[]{"image/*"};
        }
        if (kind == MediaKind.VOICE) {
            return new String[]{"audio/*"};
        }
        return new String[]{"*/*"};
    }

    private File cacheDir() {
        File dir = new File(context.getCacheDir(), "plugins/" + pluginId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Plugin cache directory is unavailable");
        }
        return dir;
    }
}
