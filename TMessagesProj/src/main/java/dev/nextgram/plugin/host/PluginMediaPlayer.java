package dev.nextgram.plugin.host;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.media.PlaybackStateMachine;
import dev.nextgram.plugin.v1.media.MediaPlaybackState;
import dev.nextgram.plugin.v1.media.MediaPlayerHandle;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;

final class PluginMediaPlayer implements MediaPlayerHandle {

    interface ReleaseListener {

        void onReleased(String id);
    }

    static final class Source {

        final String path;
        final Uri uri;
        final File generated;

        Source(String path, Uri uri) {
            this(path, uri, null);
        }

        Source(String path, Uri uri, File generated) {
            this.path = path;
            this.uri = uri;
            this.generated = generated;
        }
    }

    private final Context context;
    private final String id;
    private final Source source;
    private final PlayMediaRequest request;
    private final ReleaseListener releaseListener;
    private final PlaybackStateMachine state = new PlaybackStateMachine();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick();
        }
    };

    private CompletableFuture<MediaPlayerHandle> openFuture;
    private MediaPlayer player;
    private volatile float volume;
    private boolean released;

    PluginMediaPlayer(
            Context context,
            String id,
            Source source,
            PlayMediaRequest request,
            ReleaseListener releaseListener,
            CompletableFuture<MediaPlayerHandle> openFuture
    ) {
        this.context = context;
        this.id = id;
        this.source = source;
        this.request = request;
        this.releaseListener = releaseListener;
        this.openFuture = openFuture;
        this.volume = request.volume();
    }

    void open() {
        state.prepareStarted();
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            if (source.path != null) {
                player.setDataSource(source.path);
            } else {
                player.setDataSource(context, source.uri);
            }
            player.setLooping(request.loop());
            player.setVolume(volume, volume);
            player.setOnPreparedListener(this::onPrepared);
            player.setOnCompletionListener(this::onCompletion);
            player.setOnErrorListener(this::onError);
            player.prepareAsync();
        } catch (IOException | RuntimeException error) {
            fail(new PluginFormatException("E_UNSUPPORTED", "Media source cannot be played", error));
        }
    }

    private void onPrepared(MediaPlayer prepared) {
        if (released) {
            return;
        }
        long duration = prepared.getDuration();
        state.prepared(duration, request.startPositionMs());
        if (request.startPositionMs() > 0) {
            prepared.seekTo((int) Math.min(request.startPositionMs(), Integer.MAX_VALUE));
        }
        CompletableFuture<MediaPlayerHandle> future = openFuture;
        openFuture = null;
        if (future != null) {
            future.complete(this);
        }
    }

    private void onCompletion(MediaPlayer completed) {
        if (released) {
            return;
        }
        if (request.loop()) {
            completed.seekTo(0);
            completed.start();
            return;
        }
        state.completed();
        stopTicker();
    }

    private boolean onError(MediaPlayer failed, int what, int extra) {
        fail(new PluginFormatException("E_UNSUPPORTED", "Media playback failed"));
        return true;
    }

    private void tick() {
        if (released || player == null || !state.isPlaying()) {
            return;
        }
        try {
            state.position(player.getCurrentPosition());
        } catch (IllegalStateException ignored) {
        }
        main.postDelayed(ticker, 500);
    }

    private void startTicker() {
        main.removeCallbacks(ticker);
        main.postDelayed(ticker, 500);
    }

    private void stopTicker() {
        main.removeCallbacks(ticker);
    }

    private void fail(PluginFormatException error) {
        state.failed();
        stopTicker();
        CompletableFuture<MediaPlayerHandle> future = openFuture;
        openFuture = null;
        if (future != null) {
            future.completeExceptionally(error);
        }
        releaseInternal();
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public void play() {
        main.post(() -> {
            if (released || player == null) {
                return;
            }
            if (state.state() == MediaPlaybackState.COMPLETED) {
                player.seekTo(0);
            }
            if (state.play()) {
                try {
                    player.start();
                    startTicker();
                } catch (IllegalStateException error) {
                    fail(new PluginFormatException("E_UNSUPPORTED", "Media playback failed", error));
                }
            }
        });
    }

    @Override
    public void pause() {
        main.post(() -> {
            if (released || player == null) {
                return;
            }
            if (state.isPlaying()) {
                try {
                    player.pause();
                } catch (IllegalStateException ignored) {
                }
                state.pause();
                stopTicker();
            }
        });
    }

    @Override
    public void stop() {
        main.post(() -> {
            if (released || player == null) {
                return;
            }
            state.stop();
            stopTicker();
            try {
                if (player.isPlaying()) {
                    player.pause();
                }
                player.seekTo(0);
            } catch (IllegalStateException ignored) {
            }
        });
    }

    @Override
    public void release() {
        main.post(this::releaseInternal);
    }

    private void releaseInternal() {
        if (released) {
            return;
        }
        released = true;
        stopTicker();
        state.stop();
        if (player != null) {
            try {
                player.reset();
            } catch (IllegalStateException ignored) {
            }
            player.release();
            player = null;
        }
        if (releaseListener != null) {
            releaseListener.onReleased(id);
        }
        if (source.generated != null) {
            source.generated.delete();
        }
    }

    @Override
    public void seekTo(long positionMs) {
        main.post(() -> {
            if (released || player == null) {
                return;
            }
            state.seek(positionMs);
            try {
                player.seekTo((int) Math.min(state.positionMs(), Integer.MAX_VALUE));
            } catch (IllegalStateException ignored) {
            }
        });
    }

    @Override
    public long positionMs() {
        return state.positionMs();
    }

    @Override
    public long durationMs() {
        return state.durationMs();
    }

    @Override
    public boolean isPlaying() {
        return state.isPlaying();
    }

    @Override
    public float volume() {
        return volume;
    }

    @Override
    public void setVolume(float volume) {
        float clamped = Math.max(0f, Math.min(1f, volume));
        this.volume = clamped;
        main.post(() -> {
            if (released || player == null) {
                return;
            }
            try {
                player.setVolume(clamped, clamped);
            } catch (IllegalStateException ignored) {
            }
        });
    }

    @Override
    public MediaPlaybackState state() {
        return state.state();
    }
}
