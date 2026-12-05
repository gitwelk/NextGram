package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.media.CapturePhotoRequest;
import dev.nextgram.plugin.v1.media.PlayMediaRequest;
import dev.nextgram.plugin.v1.media.SpeakRequest;
import dev.nextgram.plugin.v1.media.VoiceRecordRequest;

public class PluginMediaPermissionTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void newMediaCallsRequireTheirPermissions() throws Exception {
        PluginMediaImpl media = media();
        assertEquals("E_PERMISSION", errorCode(media.openPlayer(playback())));
        assertEquals("E_PERMISSION", errorCode(media.startVoiceRecording(VoiceRecordRequest.builder().build())));
        assertEquals("E_PERMISSION", errorCode(media.capturePhoto(CapturePhotoRequest.builder().build())));
        assertEquals("E_PERMISSION", errorCode(media.speak(SpeakRequest.builder().text("hello").build())));
    }

    @Test
    public void grantedMediaCallsNeedTheHostRuntime() throws Exception {
        PluginMediaImpl media = media(
                Permissions.MEDIA_PLAYBACK,
                Permissions.MEDIA_RECORD,
                Permissions.MEDIA_CAMERA,
                Permissions.MEDIA_TTS);
        assertEquals("E_UNSUPPORTED", errorCode(media.openPlayer(playback())));
        assertEquals("E_UNSUPPORTED",
                errorCode(media.startVoiceRecording(VoiceRecordRequest.builder().build())));
        assertEquals("E_UNSUPPORTED",
                errorCode(media.capturePhoto(CapturePhotoRequest.builder().build())));
        assertEquals("E_UNSUPPORTED",
                errorCode(media.speak(SpeakRequest.builder().text("hello").build())));
    }

    private PluginMediaImpl media(String... permissions) throws Exception {
        File payload = folder.newFolder("payload-" + System.nanoTime());
        return new PluginMediaImpl(
                payload, null, "test.media.permission", permissions(permissions), new PluginAuditLog());
    }

    private static PlayMediaRequest playback() {
        return PlayMediaRequest.builder().source(MediaSource.asset("assets/tone.wav")).build();
    }

    private static String errorCode(CompletableFuture<?> future) {
        try {
            future.get(5, TimeUnit.SECONDS);
            fail("Expected a failed future");
            throw new AssertionError("unreachable");
        } catch (ExecutionException error) {
            Throwable cause = error.getCause();
            if (!(cause instanceof PluginFormatException)) {
                throw new AssertionError(cause);
            }
            return ((PluginFormatException) cause).code();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new AssertionError(error);
        } catch (java.util.concurrent.TimeoutException error) {
            throw new AssertionError(error);
        }
    }

    private static PluginPermissions permissions(String... granted) {
        Set<String> values = new LinkedHashSet<>();
        Collections.addAll(values, granted);
        return new PluginPermissions() {
            @Override
            public boolean isGranted(String permission) {
                return values.contains(permission);
            }

            @Override
            public void require(String permission) throws PermissionDeniedException {
                if (!values.contains(permission)) {
                    throw new PermissionDeniedException(permission);
                }
            }

            @Override
            public Set<String> granted() {
                return Collections.unmodifiableSet(values);
            }
        };
    }
}
