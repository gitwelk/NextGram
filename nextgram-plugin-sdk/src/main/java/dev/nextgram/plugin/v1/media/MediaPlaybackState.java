/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

public enum MediaPlaybackState {
    IDLE,
    PREPARING,
    READY,
    PLAYING,
    PAUSED,
    COMPLETED,
    STOPPED,
    ERROR
}
