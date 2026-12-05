package dev.nextgram.plugin.host;

import android.content.Context;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import androidx.core.content.FileProvider;

import java.io.File;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.media.RecordedAudio;
import dev.nextgram.plugin.v1.media.VoiceRecording;
import dev.nextgram.plugin.v1.media.VoiceRecordingState;

final class PluginVoiceRecorder implements VoiceRecording {

    private final Context context;
    private final String id;
    private final File output;
    private final long maxDurationMs;
    private final long maxBytes;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();

    private MediaRecorder recorder;
    private VoiceRecordingState state = VoiceRecordingState.STARTING;
    private long startedAt;
    private RecordedAudio result;
    private CompletableFuture<RecordedAudio> pendingStop;

    PluginVoiceRecorder(
            Context context,
            String id,
            File output,
            long maxDurationMs,
            long maxBytes
    ) {
        this.context = context;
        this.id = id;
        this.output = output;
        this.maxDurationMs = maxDurationMs;
        this.maxBytes = maxBytes;
    }

    void start(CompletableFuture<VoiceRecording> future) {
        synchronized (lock) {
            if (state != VoiceRecordingState.STARTING) {
                future.completeExceptionally(
                        new PluginFormatException("E_LIMIT", "Recording is already active"));
                return;
            }
        }
        try {
            recorder = createRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioEncodingBitRate(64_000);
            recorder.setAudioSamplingRate(44_100);
            recorder.setMaxDuration((int) Math.min(maxDurationMs, Integer.MAX_VALUE));
            recorder.setMaxFileSize(maxBytes);
            recorder.setOutputFile(output.getAbsolutePath());
            recorder.setOnInfoListener((source, what, extra) -> {
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED
                        || what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED) {
                    main.post(() -> stopInternal(true));
                }
            });
            recorder.prepare();
            recorder.start();
        } catch (Exception error) {
            releaseRecorder();
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.ERROR;
            }
            future.completeExceptionally(new PluginFormatException(
                    "E_UNSUPPORTED", "Voice recording cannot start", error));
            return;
        }
        synchronized (lock) {
            state = VoiceRecordingState.RECORDING;
            startedAt = SystemClock.elapsedRealtime();
        }
        future.complete(this);
    }

    @SuppressWarnings("deprecation")
    private MediaRecorder createRecorder() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new MediaRecorder(context);
        }
        return new MediaRecorder();
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public VoiceRecordingState state() {
        synchronized (lock) {
            return state;
        }
    }

    @Override
    public long elapsedMs() {
        synchronized (lock) {
            if (state == VoiceRecordingState.RECORDING) {
                return SystemClock.elapsedRealtime() - startedAt;
            }
            return result != null ? result.durationMs() : 0;
        }
    }

    @Override
    public long sizeBytes() {
        return output.isFile() ? output.length() : 0;
    }

    @Override
    public CompletableFuture<RecordedAudio> stop() {
        synchronized (lock) {
            if (result != null) {
                return CompletableFuture.completedFuture(result);
            }
            if (state != VoiceRecordingState.RECORDING) {
                return failed("E_INVALID_ARGUMENT", "Recording is not active");
            }
            if (pendingStop == null) {
                pendingStop = new CompletableFuture<>();
            }
            CompletableFuture<RecordedAudio> future = pendingStop;
            main.post(() -> stopInternal(true));
            return future;
        }
    }

    @Override
    public void cancel() {
        main.post(() -> {
            stopInternal(false);
            deleteOutput();
        });
    }

    void close() {
        main.post(() -> {
            stopInternal(false);
            deleteOutput();
        });
    }

    private void stopInternal(boolean keep) {
        CompletableFuture<RecordedAudio> future;
        long duration;
        synchronized (lock) {
            if (result != null) {
                future = pendingStop;
                pendingStop = null;
                if (future != null) {
                    future.complete(result);
                }
                return;
            }
            if (state != VoiceRecordingState.RECORDING) {
                future = pendingStop;
                pendingStop = null;
                if (future != null) {
                    future.completeExceptionally(
                            new PluginFormatException("E_INVALID_ARGUMENT", "Recording is not active"));
                }
                return;
            }
            duration = SystemClock.elapsedRealtime() - startedAt;
            future = pendingStop;
            pendingStop = null;
        }
        boolean stopped = false;
        if (recorder != null) {
            try {
                recorder.stop();
                stopped = true;
            } catch (RuntimeException ignored) {
            }
        }
        releaseRecorder();
        if (!stopped) {
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.ERROR;
            }
            if (future != null) {
                future.completeExceptionally(new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Recording was too short or interrupted"));
            }
            return;
        }
        long size = output.length();
        if (size <= 0) {
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.ERROR;
            }
            if (future != null) {
                future.completeExceptionally(new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Recording produced no audio"));
            }
            return;
        }
        if (!keep) {
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.CANCELLED;
            }
            if (future != null) {
                future.completeExceptionally(new PluginFormatException(
                        "E_CANCELLED", "Recording was cancelled"));
            }
            return;
        }
        if (size > maxBytes) {
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.ERROR;
            }
            if (future != null) {
                future.completeExceptionally(new PluginFormatException(
                        "E_INVALID_ARGUMENT", "Recording exceeds the size limit"));
            }
            return;
        }
        RecordedAudio recorded;
        try {
            recorded = new RecordedAudio(
                    FileProvider.getUriForFile(
                            context, context.getPackageName() + ".provider", output).toString(),
                    output.getName(),
                    "audio/mp4",
                    size,
                    duration);
        } catch (RuntimeException error) {
            deleteOutput();
            synchronized (lock) {
                state = VoiceRecordingState.ERROR;
            }
            if (future != null) {
                future.completeExceptionally(new PluginFormatException(
                        "E_UNSUPPORTED", "Recording cannot be shared", error));
            }
            return;
        }
        synchronized (lock) {
            result = recorded;
            state = VoiceRecordingState.STOPPED;
        }
        if (future != null) {
            future.complete(recorded);
        }
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try {
                recorder.reset();
            } catch (RuntimeException ignored) {
            }
            recorder.release();
            recorder = null;
        }
    }

    private void deleteOutput() {
        output.delete();
    }

    private static CompletableFuture<RecordedAudio> failed(String code, String message) {
        CompletableFuture<RecordedAudio> future = new CompletableFuture<>();
        future.completeExceptionally(new PluginFormatException(code, message));
        return future;
    }
}
