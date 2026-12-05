package dev.nextgram.plugin.media;

import dev.nextgram.plugin.v1.media.MediaPlaybackState;

public final class PlaybackStateMachine {

    private MediaPlaybackState state = MediaPlaybackState.IDLE;
    private long durationMs;
    private long positionMs;

    public synchronized MediaPlaybackState state() {
        return state;
    }

    public synchronized long durationMs() {
        return durationMs;
    }

    public synchronized long positionMs() {
        return positionMs;
    }

    public synchronized void prepareStarted() {
        state = MediaPlaybackState.PREPARING;
        positionMs = 0;
    }

    public synchronized void prepared(long durationMs, long startPositionMs) {
        this.durationMs = Math.max(0, durationMs);
        this.positionMs = clamp(startPositionMs, this.durationMs);
        state = MediaPlaybackState.READY;
    }

    public synchronized boolean play() {
        if (state == MediaPlaybackState.PREPARING
                || state == MediaPlaybackState.ERROR
                || state == MediaPlaybackState.STOPPED && durationMs <= 0) {
            return false;
        }
        if (state == MediaPlaybackState.COMPLETED || state == MediaPlaybackState.STOPPED) {
            positionMs = state == MediaPlaybackState.COMPLETED ? 0 : positionMs;
        }
        state = MediaPlaybackState.PLAYING;
        return true;
    }

    public synchronized void pause() {
        if (state == MediaPlaybackState.PLAYING) {
            state = MediaPlaybackState.PAUSED;
        }
    }

    public synchronized void stop() {
        if (state != MediaPlaybackState.ERROR) {
            state = MediaPlaybackState.STOPPED;
            positionMs = 0;
        }
    }

    public synchronized void seek(long requestedMs) {
        positionMs = clamp(requestedMs, durationMs);
        if (state == MediaPlaybackState.COMPLETED) {
            state = MediaPlaybackState.PAUSED;
        }
    }

    public synchronized void position(long positionMs) {
        this.positionMs = clamp(positionMs, durationMs);
    }

    public synchronized void completed() {
        if (state != MediaPlaybackState.ERROR) {
            state = MediaPlaybackState.COMPLETED;
            positionMs = durationMs;
        }
    }

    public synchronized void failed() {
        state = MediaPlaybackState.ERROR;
        positionMs = 0;
    }

    public synchronized boolean isPlaying() {
        return state == MediaPlaybackState.PLAYING;
    }

    private static long clamp(long value, long max) {
        if (value < 0) {
            return 0;
        }
        return max > 0 ? Math.min(value, max) : value;
    }
}
