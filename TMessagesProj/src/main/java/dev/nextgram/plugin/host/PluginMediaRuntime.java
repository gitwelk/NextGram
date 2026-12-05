package dev.nextgram.plugin.host;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import dev.nextgram.plugin.media.MediaPolicy;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.MediaLimits;
import dev.nextgram.plugin.v1.media.MediaPlayerHandle;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;
import dev.nextgram.plugin.v1.media.VoiceRecording;
import org.telegram.ui.PluginMediaActivity;

final class PluginMediaRuntime {

    private static final long MAX_PLAYBACK_BYTES = 16L * 1024 * 1024;

    private final Context context;
    private final String pluginId;
    private final File payloadDir;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object playersLock = new Object();
    private final Map<String, PluginMediaPlayer> players = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicBoolean closed = new AtomicBoolean();

    private PluginVoiceRecorder recorder;
    private PluginTextToSpeech speech;

    PluginMediaRuntime(Context context, String pluginId, File payloadDir) {
        this.context = context.getApplicationContext();
        this.pluginId = pluginId;
        this.payloadDir = payloadDir;
    }

    CompletableFuture<MediaPlayerHandle> openPlayer(PlayMediaRequest request) {
        CompletableFuture<MediaPlayerHandle> future = new CompletableFuture<>();
        main.post(() -> {
            if (closed.get()) {
                future.completeExceptionally(unloaded());
                return;
            }
            synchronized (playersLock) {
                if (players.size() >= MediaLimits.MAX_PLAYERS_PER_PLUGIN) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_LIMIT", "At most " + MediaLimits.MAX_PLAYERS_PER_PLUGIN
                            + " players can be open at once"));
                    return;
                }
            }
            PluginMediaPlayer.Source source;
            try {
                source = resolveSource(request.source());
            } catch (PluginFormatException error) {
                future.completeExceptionally(error);
                return;
            }
            String id = "player-" + sequence.incrementAndGet();
            PluginMediaPlayer player = new PluginMediaPlayer(
                    context, id, source, request, this::onPlayerReleased, future);
            synchronized (playersLock) {
                players.put(id, player);
            }
            player.open();
        });
        return future;
    }

    CompletableFuture<VoiceRecording> startVoiceRecording(VoiceRecordRequest request) {
        CompletableFuture<VoiceRecording> future = new CompletableFuture<>();
        main.post(() -> {
            if (closed.get()) {
                future.completeExceptionally(unloaded());
                return;
            }
            synchronized (playersLock) {
                if (recorder != null && MediaPolicy.recorderActive(recorder.state())) {
                    future.completeExceptionally(new PluginFormatException(
                            "E_LIMIT", "A recording is already active"));
                    return;
                }
            }
            if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                startRecorder(request, future);
                return;
            }
            PluginMediaActivity.requestRecordAudio(context, pluginId)
                    .whenComplete((granted, error) -> main.post(() -> {
                        if (error != null) {
                            future.completeExceptionally(new PluginFormatException(
                                    "E_UNSUPPORTED", "Microphone permission cannot be requested", error));
                            return;
                        }
                        if (granted == null || !granted) {
                            future.completeExceptionally(new PluginFormatException(
                                    "E_PERMISSION", "Microphone permission was denied"));
                            return;
                        }
                        if (closed.get()) {
                            future.completeExceptionally(unloaded());
                            return;
                        }
                        startRecorder(request, future);
                    }));
        });
        return future;
    }

    private void startRecorder(
            VoiceRecordRequest request,
            CompletableFuture<VoiceRecording> future
    ) {
        String fallback = "voice-" + System.currentTimeMillis() + ".m4a";
        String name = MediaPolicy.fileName(request.fileName(), fallback);
        if (!name.startsWith("voice-")) {
            name = "voice-" + name;
        }
        File output = new File(cacheDir(), name);
        PluginVoiceRecorder created = new PluginVoiceRecorder(
                context,
                "voice-" + sequence.incrementAndGet(),
                output,
                MediaPolicy.voiceDurationLimit(request.maxDurationMs()),
                MediaPolicy.voiceBytesLimit(request.maxBytes()));
        PluginVoiceRecorder previous;
        synchronized (playersLock) {
            previous = recorder;
            if (previous != null && MediaPolicy.recorderActive(previous.state())) {
                future.completeExceptionally(new PluginFormatException(
                        "E_LIMIT", "A recording is already active"));
                return;
            }
            recorder = created;
        }
        if (previous != null) {
            previous.close();
        }
        created.start(future);
    }

    CompletableFuture<PickedFile> capturePhoto(CapturePhotoRequest request) {
        CompletableFuture<PickedFile> future = new CompletableFuture<>();
        main.post(() -> {
            if (closed.get()) {
                future.completeExceptionally(unloaded());
                return;
            }
            File output = new File(cacheDir(), MediaPolicy.fileName(
                    request.fileName(), "photo-" + System.currentTimeMillis() + ".jpg"));
            long maxBytes = MediaPolicy.captureBytesLimit(request.maxBytes());
            PluginMediaActivity.capturePhoto(context, pluginId, output, maxBytes)
                    .whenComplete((result, error) -> main.post(() -> {
                        if (error != null) {
                            future.completeExceptionally(new PluginFormatException(
                                    "E_UNSUPPORTED", "Camera cannot be opened", error));
                            return;
                        }
                        if (result == null || result.cancelled) {
                            future.completeExceptionally(new PluginFormatException(
                                    "E_CANCELLED", "Photo capture was cancelled"));
                            return;
                        }
                        if (result.errorCode != null) {
                            future.completeExceptionally(new PluginFormatException(
                                    result.errorCode,
                                    result.errorMessage != null ? result.errorMessage : "Photo capture failed"));
                            return;
                        }
                        future.complete(new PickedFile(
                                result.contentUri,
                                result.displayName,
                                "image/jpeg",
                                result.size));
                    }));
        });
        return future;
    }

    CompletableFuture<Void> speak(SpeakRequest request) {
        if (closed.get()) {
            CompletableFuture<Void> future = new CompletableFuture<>();
            future.completeExceptionally(unloaded());
            return future;
        }
        return speech().speak(request);
    }

    void stopSpeaking() {
        if (speech != null) {
            speech.stopSpeaking();
        }
    }

    boolean isSpeaking() {
        return speech != null && speech.isSpeaking();
    }

    void onAppBackgrounded() {
        main.post(() -> {
            List<PluginMediaPlayer> active;
            synchronized (playersLock) {
                active = new ArrayList<>(players.values());
            }
            for (PluginMediaPlayer player : active) {
                player.stop();
            }
            PluginVoiceRecorder activeRecorder;
            synchronized (playersLock) {
                activeRecorder = recorder;
                recorder = null;
            }
            if (activeRecorder != null) {
                activeRecorder.cancel();
            }
            if (speech != null) {
                speech.stopSpeaking();
            }
        });
    }

    void onPermissionRevoked(String permission) {
        switch (permission) {
            case dev.nextgram.plugin.v1.Permissions.MEDIA_PLAYBACK:
                stopPlayers();
                break;
            case dev.nextgram.plugin.v1.Permissions.MEDIA_RECORD:
                cancelRecorder();
                break;
            case dev.nextgram.plugin.v1.Permissions.MEDIA_TTS:
                stopSpeaking();
                break;
            default:
                break;
        }
    }

    void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        main.post(() -> {
            releasePlayers();
            PluginVoiceRecorder activeRecorder;
            synchronized (playersLock) {
                activeRecorder = recorder;
                recorder = null;
            }
            if (activeRecorder != null) {
                activeRecorder.close();
            }
            if (speech != null) {
                speech.close();
                speech = null;
            }
        });
    }

    private void stopPlayers() {
        main.post(() -> {
            List<PluginMediaPlayer> active;
            synchronized (playersLock) {
                active = new ArrayList<>(players.values());
            }
            for (PluginMediaPlayer player : active) {
                player.stop();
            }
        });
    }

    private void releasePlayers() {
        List<PluginMediaPlayer> active;
        synchronized (playersLock) {
            active = new ArrayList<>(players.values());
            players.clear();
        }
        for (PluginMediaPlayer player : active) {
            player.release();
        }
    }

    private void cancelRecorder() {
        main.post(() -> {
            PluginVoiceRecorder activeRecorder;
            synchronized (playersLock) {
                activeRecorder = recorder;
                recorder = null;
            }
            if (activeRecorder != null) {
                activeRecorder.cancel();
            }
        });
    }

    private PluginTextToSpeech speech() {
        if (speech == null) {
            speech = new PluginTextToSpeech(context);
        }
        return speech;
    }

    private void onPlayerReleased(String id) {
        synchronized (playersLock) {
            players.remove(id);
        }
    }

    private PluginMediaPlayer.Source resolveSource(MediaSource source) throws PluginFormatException {
        switch (source.kind()) {
            case ASSET: {
                File asset = resolveAsset(source.assetPath());
                if (asset == null || !asset.isFile()) {
                    throw new PluginFormatException(
                            "E_INVALID_ARGUMENT", "Asset path must stay inside assets/");
                }
                return new PluginMediaPlayer.Source(asset.getAbsolutePath(), null);
            }
            case FILE: {
                String authority = PluginMediaUris.providerAuthority(context.getPackageName());
                if (!PluginMediaUris.isPluginMediaUri(authority, source.contentUri())) {
                    throw new PluginFormatException(
                            "E_INVALID_ARGUMENT",
                            "Media URI must point inside the plugin media cache");
                }
                Uri uri;
                try {
                    uri = Uri.parse(source.contentUri());
                } catch (RuntimeException error) {
                    throw new PluginFormatException("E_INVALID_ARGUMENT", "Media URI is invalid");
                }
                return new PluginMediaPlayer.Source(null, uri);
            }
            case BYTES: {
                byte[] bytes = source.bytes();
                if (bytes.length == 0 || bytes.length > MAX_PLAYBACK_BYTES) {
                    throw new PluginFormatException(
                            "E_INVALID_ARGUMENT", "Media bytes are empty or too large");
                }
                File target = new File(cacheDir(), "playback-" + System.currentTimeMillis() + ".bin");
                try (FileOutputStream output = new FileOutputStream(target)) {
                    output.write(bytes);
                } catch (IOException error) {
                    throw new PluginFormatException(
                            "E_UNSUPPORTED", "Media bytes cannot be stored", error);
                }
                return new PluginMediaPlayer.Source(target.getAbsolutePath(), null, target);
            }
            default:
                throw new PluginFormatException("E_INVALID_ARGUMENT", "Unsupported media source");
        }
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

    private File cacheDir() {
        File dir = new File(context.getCacheDir(), "plugins/" + pluginId);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Plugin cache directory is unavailable");
        }
        PluginMediaCache.cleanup(dir);
        return dir;
    }

    private static PluginFormatException unloaded() {
        return new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded");
    }
}
