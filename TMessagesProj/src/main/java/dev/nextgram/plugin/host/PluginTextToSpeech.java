package dev.nextgram.plugin.host;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.media.MediaLimits;
import dev.nextgram.plugin.v1.media.SpeakRequest;

final class PluginTextToSpeech {

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ArrayDeque<QueuedSpeech> pending = new ArrayDeque<>();
    private final Set<String> active = new HashSet<>();

    private TextToSpeech engine;
    private int sequence;
    private boolean initialized;
    private boolean closed;
    private volatile boolean speaking;

    PluginTextToSpeech(Context context) {
        this.context = context;
    }

    CompletableFuture<Void> speak(SpeakRequest request) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        main.post(() -> {
            if (closed) {
                future.completeExceptionally(
                        new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded"));
                return;
            }
            if (pending.size() >= MediaLimits.MAX_SPEECH_QUEUE) {
                future.completeExceptionally(
                        new PluginFormatException("E_LIMIT", "Speech queue is full"));
                return;
            }
            pending.add(new QueuedSpeech(request, future));
            ensureInitialized();
            refreshSpeaking();
        });
        return future;
    }

    void stopSpeaking() {
        main.post(() -> {
            if (!pending.isEmpty()) {
                QueuedSpeech speech;
                while ((speech = pending.poll()) != null) {
                    speech.future.completeExceptionally(
                            new PluginFormatException("E_CANCELLED", "Speech was stopped"));
                }
            }
            active.clear();
            if (engine != null) {
                engine.stop();
            }
            refreshSpeaking();
        });
    }

    boolean isSpeaking() {
        return speaking;
    }

    void close() {
        main.post(() -> {
            closed = true;
            QueuedSpeech speech;
            while ((speech = pending.poll()) != null) {
                speech.future.completeExceptionally(
                        new PluginFormatException("E_UNSUPPORTED", "Plugin is unloaded"));
            }
            active.clear();
            if (engine != null) {
                engine.stop();
                engine.shutdown();
                engine = null;
            }
            speaking = false;
        });
    }

    private void ensureInitialized() {
        if (engine != null || closed) {
            return;
        }
        try {
            engine = new TextToSpeech(context, status -> main.post(() -> onInit(status)));
        } catch (RuntimeException error) {
            engine = null;
            failPending("E_UNSUPPORTED", "Text to speech is unavailable");
            return;
        }
        engine.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String utteranceId) {
                main.post(() -> {
                    active.add(utteranceId);
                    refreshSpeaking();
                });
            }

            @Override
            public void onDone(String utteranceId) {
                main.post(() -> {
                    active.remove(utteranceId);
                    refreshSpeaking();
                });
            }

            @Override
            public void onError(String utteranceId) {
                main.post(() -> {
                    active.remove(utteranceId);
                    refreshSpeaking();
                });
            }
        });
    }

    private void onInit(int status) {
        if (closed) {
            return;
        }
        if (status != TextToSpeech.SUCCESS) {
            failPending("E_UNSUPPORTED", "Text to speech is unavailable");
            return;
        }
        initialized = true;
        drain();
    }

    private void drain() {
        if (!initialized || closed) {
            return;
        }
        QueuedSpeech speech;
        while ((speech = pending.poll()) != null) {
            SpeakRequest request = speech.request;
            Locale locale = request.locale() == null || request.locale().isBlank()
                    ? Locale.getDefault()
                    : Locale.forLanguageTag(request.locale());
            int language = engine.setLanguage(locale);
            if (language == TextToSpeech.LANG_MISSING_DATA
                    || language == TextToSpeech.LANG_NOT_SUPPORTED) {
                speech.future.completeExceptionally(
                        new PluginFormatException("E_INVALID_ARGUMENT", "Speech language is unavailable"));
                continue;
            }
            engine.setSpeechRate(clamp(request.rate(), MediaLimits.MIN_SPEECH_RATE, MediaLimits.MAX_SPEECH_RATE));
            engine.setPitch(clamp(request.pitch(), MediaLimits.MIN_SPEECH_PITCH, MediaLimits.MAX_SPEECH_PITCH));
            String utteranceId = request.utteranceId();
            if (utteranceId == null || utteranceId.isBlank()) {
                utteranceId = "ngp-tts-" + (++sequence);
            }
            int mode = request.flushQueue() ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            if (request.flushQueue()) {
                active.clear();
            }
            active.add(utteranceId);
            int result = engine.speak(request.text(), mode, null, utteranceId);
            if (result == TextToSpeech.SUCCESS) {
                speech.future.complete(null);
            } else {
                active.remove(utteranceId);
                speech.future.completeExceptionally(
                        new PluginFormatException("E_UNSUPPORTED", "Text to speech rejected the request"));
            }
        }
        refreshSpeaking();
    }

    private void failPending(String code, String message) {
        QueuedSpeech speech;
        while ((speech = pending.poll()) != null) {
            speech.future.completeExceptionally(new PluginFormatException(code, message));
        }
        if (engine != null) {
            engine.shutdown();
            engine = null;
        }
        refreshSpeaking();
    }

    private void refreshSpeaking() {
        speaking = !active.isEmpty() || !pending.isEmpty();
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static final class QueuedSpeech {

        final SpeakRequest request;
        final CompletableFuture<Void> future;

        QueuedSpeech(SpeakRequest request, CompletableFuture<Void> future) {
            this.request = request;
            this.future = future;
        }
    }
}
