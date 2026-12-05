package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;

import dev.nextgram.plugin.v1.host.SoundRole;

public class AndroidSoundHooksTest {

    @Test
    public void notificationGateIgnoresInAppOnlyChanges() {
        Map<SoundRole, String> previous = sounds("/cache/notify.ogg", null);
        Map<SoundRole, String> next = sounds("/cache/notify.ogg", "/cache/sent.ogg");

        assertFalse(AndroidSoundHooks.notificationSoundChanged(previous, next));
    }

    @Test
    public void notificationGateDetectsIdentifierChange() {
        Map<SoundRole, String> previous = sounds("/cache/notify.ogg", null);
        Map<SoundRole, String> next = sounds("/cache/notify-2.ogg", null);

        assertTrue(AndroidSoundHooks.notificationSoundChanged(previous, next));
        assertTrue(AndroidSoundHooks.notificationSoundChanged(previous, sounds(null, null)));
    }

    @Test
    public void soundMappingGateDetectsAnyRoleChange() {
        Map<SoundRole, String> previous = sounds("/cache/notify.ogg", null);
        Map<SoundRole, String> next = sounds("/cache/notify.ogg", "/cache/sent.ogg");

        assertFalse(AndroidResourceApplier.soundMappingsChanged(previous, previous));
        assertTrue(AndroidResourceApplier.soundMappingsChanged(previous, next));
    }

    private static Map<SoundRole, String> sounds(String notification, String sent) {
        Map<SoundRole, String> sounds = new EnumMap<>(SoundRole.class);
        if (notification != null) {
            sounds.put(SoundRole.NOTIFICATION, notification);
        }
        if (sent != null) {
            sounds.put(SoundRole.IN_APP_SENT, sent);
        }
        return sounds;
    }
}
