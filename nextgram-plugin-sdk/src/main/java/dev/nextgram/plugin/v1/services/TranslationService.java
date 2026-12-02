package dev.nextgram.plugin.v1.services;

import java.util.concurrent.CompletableFuture;

public interface TranslationService {

    CompletableFuture<TranslationResult> translate(TranslationRequest request);
}
