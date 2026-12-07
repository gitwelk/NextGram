/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.media;

import java.util.concurrent.CompletableFuture;

public interface VoiceRecording {

    String id();

    VoiceRecordingState state();

    long elapsedMs();

    long sizeBytes();

    CompletableFuture<RecordedAudio> stop();

    void cancel();
}
