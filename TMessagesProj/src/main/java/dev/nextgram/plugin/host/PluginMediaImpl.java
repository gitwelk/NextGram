package dev.nextgram.plugin.host;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.nextgram.plugin.v1.Media;
import dev.nextgram.plugin.v1.Messages;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.PickFileRequest;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.MediaPlayerHandle;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;
import dev.nextgram.plugin.v1.media.VoiceRecording;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;
import dev.nextgram.plugin.media.MediaPolicy;

public final class PluginMediaImpl implements Media {

    public interface Picker {

        CompletableFuture<PickedFile> pick(PickFileRequest request);
    }

    private static final long MAX_ASSET_BYTES = 16L * 1024 * 1024;

    private final File payloadDir;
    private final String pluginId;
    private final PluginPermissions permissions;
    private final PluginAuditLog audit;
    private final PluginRuntime runtime;
    private final ExecutorService executor;
    private final Set<CompletableFuture<byte[]>> pending = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();
    private volatile Picker picker;
    private volatile PluginMediaRuntime mediaRuntime;

    public PluginMediaImpl(
            File payloadDir,
            File cacheDir,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(payloadDir, pluginId, permissions, audit, null);
    }

    public PluginMediaImpl(
            PluginRuntime runtime,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit
    ) {
        this(payloadDirOf(runtime, pluginId), pluginId, permissions, audit, runtime);
    }

    private PluginMediaImpl(
            File payloadDir,
            String pluginId,
            PluginPermissions permissions,
            PluginAuditLog audit,
            PluginRuntime runtime
    ) {
        this.payloadDir = payloadDir;
        this.pluginId = pluginId;
        this.permissions = permissions;
        this.audit = audit;
        this.runtime = runtime;
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "nextgram-media-" + pluginId);
            thread.setDaemon(true);
            return thread;
        });
    }

    public void setPicker(Picker picker) {
        this.picker = picker;
    }

    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        PluginMediaRuntime runtime = mediaRuntime;
        if (runtime != null) {
            runtime.close();
        }
        Picker currentPicker = picker;
        if (currentPicker instanceof AutoCloseable) {
            try {
                ((AutoCloseable) currentPicker).close();
            } catch (Exception ignored) {
            }
        }
        for (CompletableFuture<byte[]> future : pending) {
            future.completeExceptionally(shutdownFailure());
        }
        pending.clear();
        executor.shutdownNow();
    }

    @Override
    public CompletableFuture<PickedFile> pickFile(PickFileRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_READ)) {
            return failed("E_PERMISSION", "Permission is required: media.read");
        }
        if (request == null) {
            return failed("E_INVALID_ARGUMENT", "Pick request is required");
        }
        Picker currentPicker = picker;
        if (currentPicker == null) {
            return failed("E_UNSUPPORTED", "The host file picker is not available in this build");
        }
        return currentPicker.pick(request);
    }

    @Override
    public CompletableFuture<byte[]> readAsset(String path) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_READ)) {
            return failed("E_PERMISSION", "Permission is required: media.read");
        }
        File asset = resolveAsset(path);
        if (asset == null) {
            return failed("E_INVALID_ARGUMENT", "Asset path must stay inside assets/");
        }
        CompletableFuture<byte[]> future = new CompletableFuture<>();
        pending.add(future);
        if (closed.get()) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
            return future;
        }
        try {
            executor.execute(() -> readAsset(asset, future));
        } catch (RejectedExecutionException error) {
            pending.remove(future);
            future.completeExceptionally(shutdownFailure());
        }
        return future;
    }

    private void readAsset(File asset, CompletableFuture<byte[]> future) {
        try {
            if (!asset.isFile()) {
                future.completeExceptionally(new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Asset not found"));
                return;
            }
            if (asset.length() > MAX_ASSET_BYTES) {
                future.completeExceptionally(new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Asset exceeds 16 MB"));
                return;
            }
            future.complete(Files.readAllBytes(asset.toPath()));
        } catch (IOException error) {
            future.completeExceptionally(new PluginFormatException(
                    "E_INVALID_ARGUMENT", "Asset is not readable", error));
        } finally {
            pending.remove(future);
        }
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendPhoto(SendMediaRequest request) {
        return sendMedia(request);
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendDocument(SendMediaRequest request) {
        return sendMedia(request);
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendVoice(SendMediaRequest request) {
        return sendMedia(request);
    }

    @Override
    public CompletableFuture<MessageSnapshot> sendSticker(SendMediaRequest request) {
        return sendMedia(request);
    }

    private CompletableFuture<MessageSnapshot> sendMedia(SendMediaRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_WRITE)) {
            return failed("E_PERMISSION", "Permission is required: media.write");
        }
        if (!permissions.isGranted(Permissions.MESSAGES_SEND)) {
            return failed("E_PERMISSION", "Permission is required: messages.send");
        }
        if (request == null || request.source() == null) {
            return failed("E_INVALID_ARGUMENT", "Media request and source are required");
        }
        if (request.source().kind() == MediaSource.Kind.ASSET
                && resolveAsset(request.source().assetPath()) == null) {
            return failed("E_INVALID_ARGUMENT", "Asset path must stay inside assets/");
        }
        Messages messages = messages();
        if (messages == null) {
            return failed("E_UNSUPPORTED", "Media sending is not available in this build");
        }
        audit("media_send", "requested", request);
        try {
            return messages.sendMedia(request);
        } catch (RuntimeException error) {
            return failed("E_UNSUPPORTED", "Media sending is not available in this build");
        }
    }

    private Messages messages() {
        if (runtime == null) {
            return null;
        }
        PluginContext context = runtime.pluginContext(pluginId);
        return context != null ? context.messages() : null;
    }

    @Override
    public CompletableFuture<MediaPlayerHandle> openPlayer(PlayMediaRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_PLAYBACK)) {
            return failed("E_PERMISSION", "Permission is required: media.playback");
        }
        String problem = MediaPolicy.playbackProblem(request);
        if (problem != null) {
            return failed("E_INVALID_ARGUMENT", problem);
        }
        PluginMediaRuntime runtime = mediaRuntime();
        if (runtime == null) {
            return failed("E_UNSUPPORTED", "Media playback is not available in this build");
        }
        audit("media_playback", "requested");
        return runtime.openPlayer(request);
    }

    @Override
    public CompletableFuture<VoiceRecording> startVoiceRecording(VoiceRecordRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_RECORD)) {
            return failed("E_PERMISSION", "Permission is required: media.record");
        }
        String problem = MediaPolicy.recordProblem(request);
        if (problem != null) {
            return failed("E_INVALID_ARGUMENT", problem);
        }
        PluginMediaRuntime runtime = mediaRuntime();
        if (runtime == null) {
            return failed("E_UNSUPPORTED", "Voice recording is not available in this build");
        }
        audit("media_record", "requested");
        return runtime.startVoiceRecording(request);
    }

    @Override
    public CompletableFuture<PickedFile> capturePhoto(CapturePhotoRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_CAMERA)) {
            return failed("E_PERMISSION", "Permission is required: media.camera");
        }
        String problem = MediaPolicy.captureProblem(request);
        if (problem != null) {
            return failed("E_INVALID_ARGUMENT", problem);
        }
        PluginMediaRuntime runtime = mediaRuntime();
        if (runtime == null) {
            return failed("E_UNSUPPORTED", "Camera capture is not available in this build");
        }
        audit("media_camera", "requested");
        return runtime.capturePhoto(request);
    }

    @Override
    public CompletableFuture<Void> speak(SpeakRequest request) {
        if (closed.get()) {
            return failed("E_UNSUPPORTED", "Plugin is unloaded");
        }
        if (!permissions.isGranted(Permissions.MEDIA_TTS)) {
            return failed("E_PERMISSION", "Permission is required: media.tts");
        }
        String problem = MediaPolicy.speechProblem(request);
        if (problem != null) {
            return failed("E_INVALID_ARGUMENT", problem);
        }
        PluginMediaRuntime runtime = mediaRuntime();
        if (runtime == null) {
            return failed("E_UNSUPPORTED", "Text to speech is not available in this build");
        }
        audit("media_tts", "requested");
        return runtime.speak(request);
    }

    @Override
    public void stopSpeaking() {
        PluginMediaRuntime runtime = mediaRuntime;
        if (runtime != null) {
            runtime.stopSpeaking();
        }
    }

    @Override
    public boolean isSpeaking() {
        PluginMediaRuntime runtime = mediaRuntime;
        return runtime != null && runtime.isSpeaking();
    }

    void onAppBackgrounded() {
        PluginMediaRuntime runtime = mediaRuntime;
        if (runtime != null) {
            runtime.onAppBackgrounded();
        }
    }

    void onPermissionRevoked(String permission) {
        PluginMediaRuntime runtime = mediaRuntime;
        if (runtime != null) {
            runtime.onPermissionRevoked(permission);
        }
    }

    private PluginMediaRuntime mediaRuntime() {
        if (runtime == null) {
            return null;
        }
        PluginMediaRuntime current = mediaRuntime;
        if (current != null) {
            return current;
        }
        synchronized (this) {
            if (mediaRuntime == null) {
                mediaRuntime = new PluginMediaRuntime(runtime.appContext(), pluginId, payloadDir);
            }
            return mediaRuntime;
        }
    }

    private void audit(String action, String result) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId,
                action,
                -1,
                0,
                0,
                new int[0],
                result,
                System.currentTimeMillis()
        );
    }

    private File resolveAsset(String path) {
        if (payloadDir == null || path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.replace('\\', '/');
        if (!normalized.startsWith("assets/") || normalized.contains("..")) {
            return null;
        }
        File root = new File(payloadDir, "assets");
        File target = new File(payloadDir, normalized);
        try {
            String rootPath = root.getCanonicalPath();
            String targetPath = target.getCanonicalPath();
            if (!targetPath.startsWith(rootPath + File.separator)) {
                return null;
            }
            return target;
        } catch (IOException error) {
            return null;
        }
    }

    private static File payloadDirOf(PluginRuntime runtime, String pluginId) {
        if (runtime == null || pluginId == null) {
            return null;
        }
        InstalledPlugin descriptor = runtime.installedPlugin(pluginId);
        if (descriptor == null || descriptor.payloadPath() == null) {
            return null;
        }
        return new File(descriptor.payloadPath());
    }

    private void audit(String action, String result, SendMediaRequest request) {
        if (audit == null) {
            return;
        }
        audit.record(
                pluginId,
                action,
                request.account(),
                request.dialogId(),
                0,
                new int[0],
                result,
                System.currentTimeMillis()
        );
    }

    private static PluginFormatException shutdownFailure() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }

    private static <T> CompletableFuture<T> failed(String code, String message) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }
}
