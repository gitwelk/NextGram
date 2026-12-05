package dev.nextgram.plugin.media;

import java.util.Locale;

import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.MediaLimits;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordingState;

public final class MediaPolicy {

    private MediaPolicy() {
    }

    public static String playbackProblem(PlayMediaRequest request) {
        if (request == null || request.source() == null) {
            return "A media source is required";
        }
        if (request.volume() < 0f || request.volume() > 1f || Float.isNaN(request.volume())) {
            return "Volume must be between 0 and 1";
        }
        if (request.startPositionMs() < 0) {
            return "Start position must not be negative";
        }
        if (request.source().kind() == MediaSource.Kind.BYTES && request.source().bytes().length == 0) {
            return "Media bytes are empty";
        }
        return null;
    }

    public static String recordProblem(VoiceRecordRequest request) {
        if (request == null) {
            return "A recording request is required";
        }
        if (request.maxDurationMs() <= 0) {
            return "Maximum duration must be positive";
        }
        if (request.maxBytes() <= 0) {
            return "Maximum size must be positive";
        }
        return null;
    }

    public static String captureProblem(CapturePhotoRequest request) {
        if (request == null) {
            return "A capture request is required";
        }
        if (request.maxBytes() <= 0) {
            return "Maximum size must be positive";
        }
        return null;
    }

    public static String speechProblem(SpeakRequest request) {
        if (request == null) {
            return "A speech request is required";
        }
        if (request.text() == null || request.text().trim().isEmpty()) {
            return "Speech text is required";
        }
        if (request.text().length() > MediaLimits.MAX_SPEECH_CHARS) {
            return "Speech text exceeds " + MediaLimits.MAX_SPEECH_CHARS + " characters";
        }
        if (Float.isNaN(request.rate())
                || request.rate() < MediaLimits.MIN_SPEECH_RATE
                || request.rate() > MediaLimits.MAX_SPEECH_RATE) {
            return "Speech rate is outside the supported range";
        }
        if (Float.isNaN(request.pitch())
                || request.pitch() < MediaLimits.MIN_SPEECH_PITCH
                || request.pitch() > MediaLimits.MAX_SPEECH_PITCH) {
            return "Speech pitch is outside the supported range";
        }
        if (request.locale() != null && !request.locale().isBlank()
                && !isLocaleSupported(request.locale())) {
            return "Speech locale is not a valid language tag";
        }
        return null;
    }

    public static long voiceDurationLimit(long requested) {
        return clamp(requested, MediaLimits.DEFAULT_VOICE_DURATION_MS, MediaLimits.MAX_VOICE_DURATION_MS);
    }

    public static long voiceBytesLimit(long requested) {
        return clamp(requested, MediaLimits.DEFAULT_VOICE_BYTES, MediaLimits.MAX_VOICE_BYTES);
    }

    public static long captureBytesLimit(long requested) {
        return clamp(requested, MediaLimits.DEFAULT_CAPTURE_BYTES, MediaLimits.MAX_CAPTURE_BYTES);
    }

    public static boolean recorderActive(VoiceRecordingState state) {
        return state == VoiceRecordingState.STARTING || state == VoiceRecordingState.RECORDING;
    }

    public static String fileName(String requested, String fallback) {
        String candidate = requested != null ? requested.trim() : "";
        if (candidate.isEmpty()) {
            candidate = fallback;
        }
        candidate = candidate.replace('\\', '_').replace('/', '_');
        candidate = candidate.replaceAll("[^A-Za-z0-9._-]", "_");
        if (candidate.isEmpty() || ".".equals(candidate) || "..".equals(candidate)) {
            candidate = fallback;
        }
        if (candidate.length() > 96) {
            int dot = candidate.lastIndexOf('.');
            String extension = dot > 0 ? candidate.substring(dot) : "";
            candidate = candidate.substring(0, 96 - extension.length()) + extension;
        }
        return candidate;
    }

    private static boolean isLocaleSupported(String tag) {
        Locale locale = Locale.forLanguageTag(tag);
        return !locale.getLanguage().isEmpty();
    }

    private static long clamp(long value, long fallback, long max) {
        if (value <= 0) {
            return fallback;
        }
        return Math.min(value, max);
    }
}
