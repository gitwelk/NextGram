package dev.nextgram.plugin.v1;

import java.util.concurrent.CompletableFuture;

public interface Clipboard {

    int MAX_TEXT_LENGTH = 64 * 1024;

    CompletableFuture<String> read();

    CompletableFuture<Void> write(String text);
}
