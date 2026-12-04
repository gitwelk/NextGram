package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.capabilities.PickFileRequest;
import dev.nextgram.plugin.v1.capabilities.PickedFile;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public interface Media {

    CompletableFuture<PickedFile> pickFile(PickFileRequest request);

    CompletableFuture<byte[]> readAsset(String path);

    CompletableFuture<MessageSnapshot> sendPhoto(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendDocument(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendVoice(SendMediaRequest request);

    CompletableFuture<MessageSnapshot> sendSticker(SendMediaRequest request);
}
