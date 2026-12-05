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
