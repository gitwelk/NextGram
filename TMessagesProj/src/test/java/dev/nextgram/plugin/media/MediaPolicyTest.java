package dev.nextgram.plugin.media;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.MediaLimits;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordingState;

public class MediaPolicyTest {

    @Test
    public void clampsVoiceLimitsToDefaultsAndCaps() {
        assertEquals(MediaLimits.DEFAULT_VOICE_DURATION_MS, MediaPolicy.voiceDurationLimit(0));
        assertEquals(MediaLimits.MAX_VOICE_DURATION_MS,
                MediaPolicy.voiceDurationLimit(Long.MAX_VALUE));
        assertEquals(90_000, MediaPolicy.voiceDurationLimit(90_000));
        assertEquals(MediaLimits.DEFAULT_VOICE_BYTES, MediaPolicy.voiceBytesLimit(0));
        assertEquals(MediaLimits.MAX_VOICE_BYTES, MediaPolicy.voiceBytesLimit(Long.MAX_VALUE));
        assertEquals(MediaLimits.DEFAULT_CAPTURE_BYTES, MediaPolicy.captureBytesLimit(0));
        assertEquals(MediaLimits.MAX_CAPTURE_BYTES, MediaPolicy.captureBytesLimit(Long.MAX_VALUE));
    }

    @Test
    public void validatesPlaybackRequests() {
        assertNull(MediaPolicy.playbackProblem(PlayMediaRequest.builder()
                .source(MediaSource.asset("assets/tone.wav"))
                .build()));
        assertTrue(MediaPolicy.playbackProblem(PlayMediaRequest.builder().build()) != null);
        assertTrue(MediaPolicy.playbackProblem(PlayMediaRequest.builder()
                .source(MediaSource.asset("assets/tone.wav"))
                .volume(1.5f)
                .build()) != null);
        assertTrue(MediaPolicy.playbackProblem(PlayMediaRequest.builder()
                .source(MediaSource.asset("assets/tone.wav"))
                .startPositionMs(-1)
                .build()) != null);
    }

    @Test
    public void validatesSpeechRequests() {
        assertNull(MediaPolicy.speechProblem(SpeakRequest.builder().text("hello").build()));
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder().text("  ").build()) != null);
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder()
                .text(repeat('a', MediaLimits.MAX_SPEECH_CHARS + 1))
                .build()) != null);
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder()
                .text("hello").rate(5f).build()) != null);
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder()
                .text("hello").rate(Float.NaN).build()) != null);
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder()
                .text("hello").pitch(Float.NaN).build()) != null);
        assertTrue(MediaPolicy.speechProblem(SpeakRequest.builder()
                .text("hello").locale("not a locale").build()) != null);
    }

    @Test
    public void validatesRecordingAndCaptureRequests() {
        assertNull(MediaPolicy.recordProblem(VoiceRecordRequest.builder().build()));
        assertTrue(MediaPolicy.recordProblem(
                VoiceRecordRequest.builder().maxDurationMs(-1).build()) != null);
        assertNull(MediaPolicy.captureProblem(CapturePhotoRequest.builder().build()));
        assertTrue(MediaPolicy.captureProblem(
                CapturePhotoRequest.builder().maxBytes(-1).build()) != null);
    }

    @Test
    public void sanitizesFileNames() {
        assertEquals("voice.m4a", MediaPolicy.fileName("", "voice.m4a"));
        assertEquals("a_b_c.m4a", MediaPolicy.fileName("a/b\\c.m4a", "fallback.m4a"));
        assertEquals("voice.m4a", MediaPolicy.fileName("..", "voice.m4a"));
        assertTrue(MediaPolicy.fileName(repeat('x', 200) + ".m4a", "voice.m4a").length() <= 96);
    }

    @Test
    public void identifiesActiveRecordings() {
        assertTrue(MediaPolicy.recorderActive(VoiceRecordingState.STARTING));
        assertTrue(MediaPolicy.recorderActive(VoiceRecordingState.RECORDING));
        assertTrue(!MediaPolicy.recorderActive(VoiceRecordingState.STOPPED));
        assertTrue(!MediaPolicy.recorderActive(VoiceRecordingState.CANCELLED));
        assertTrue(!MediaPolicy.recorderActive(VoiceRecordingState.ERROR));
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }
}
