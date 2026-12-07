/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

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

public interface Media {

    CompletableFuture<PickedFile> pickFile(PickFileRequest request);

    CompletableFuture<byte[]> readAsset(String path);

    CompletableFuture<MessageSnapshot> sendPhoto(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendDocument(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendVoice(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendSticker(SendMediaRequest request);

    CompletableFuture<MediaPlayerHandle> openPlayer(PlayMediaRequest request);

    CompletableFuture<VoiceRecording> startVoiceRecording(VoiceRecordRequest request);

    CompletableFuture<PickedFile> capturePhoto(CapturePhotoRequest request);

    CompletableFuture<Void> speak(SpeakRequest request);

    void stopSpeaking();

    boolean isSpeaking();
}
