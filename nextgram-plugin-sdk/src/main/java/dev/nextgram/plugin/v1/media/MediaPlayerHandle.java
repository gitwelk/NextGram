/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public interface MediaPlayerHandle {

    String id();

    void play();

    void pause();

    void stop();

    void release();

    void seekTo(long positionMs);

    long positionMs();

    long durationMs();

    boolean isPlaying();

    float volume();

    void setVolume(float volume);

    MediaPlaybackState state();
}
