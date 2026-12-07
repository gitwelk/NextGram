/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public final class MediaLimits {

    public static final int MAX_PLAYERS_PER_PLUGIN = 2;

    public static final long DEFAULT_VOICE_DURATION_MS = 60_000L;
    public static final long MAX_VOICE_DURATION_MS = 300_000L;
    public static final long DEFAULT_VOICE_BYTES = 8L * 1024 * 1024;
    public static final long MAX_VOICE_BYTES = 16L * 1024 * 1024;

    public static final long DEFAULT_CAPTURE_BYTES = 8L * 1024 * 1024;
    public static final long MAX_CAPTURE_BYTES = 16L * 1024 * 1024;

    public static final int MAX_SPEECH_CHARS = 4_000;
    public static final int MAX_SPEECH_QUEUE = 8;
    public static final float MIN_SPEECH_RATE = 0.5f;
    public static final float MAX_SPEECH_RATE = 2.0f;
    public static final float MIN_SPEECH_PITCH = 0.5f;
    public static final float MAX_SPEECH_PITCH = 2.0f;

    private MediaLimits() {
    }
}
