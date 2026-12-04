package dev.nextgram.plugin.v1;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PermissionsTest {

    @Test
    public void exposesNewCapabilityPermissions() {
        String[] added = {
                Permissions.UI_RESOURCES,
                Permissions.UI_STRINGS,
                Permissions.MESSAGES_REACT,
                Permissions.MESSAGES_AUTOMATION,
                Permissions.CHATS_MEMBERS_READ,
                Permissions.CHATS_CREATE,
                Permissions.CHATS_JOIN,
                Permissions.CHATS_ADMIN,
                Permissions.INTERNAL_ACCESS
        };
        for (String permission : added) {
            assertTrue(permission, Permissions.isKnown(permission));
            assertFalse(permission, Permissions.isDefaultGranted(permission));
            assertTrue(permission, Permissions.requiresMinHost(permission));
        }
    }

    @Test
    public void raisesMediaWriteRiskAndKeepsCriticalGrantsOff() {
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.MEDIA_WRITE));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.CHATS_ADMIN));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.MESSAGES_AUTOMATION));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.INTERNAL_ACCESS));
        assertFalse(Permissions.isDefaultGranted(Permissions.CHATS_ADMIN));
        assertFalse(Permissions.isDefaultGranted(Permissions.MESSAGES_AUTOMATION));
        assertFalse(Permissions.isDefaultGranted(Permissions.INTERNAL_ACCESS));
    }

    @Test
    public void keepsBackgroundPermissionButMarksItInert() {
        assertTrue(Permissions.isKnown(Permissions.MESSAGES_BACKGROUND));
        assertTrue(Permissions.isInert(Permissions.MESSAGES_BACKGROUND));
        assertFalse(Permissions.isInert(Permissions.MESSAGES_AUTOMATION));
    }

    @Test
    public void keepsBlockedSurfacesBlocked() {
        assertTrue(Permissions.isBlocked("secret_chats"));
        assertTrue(Permissions.isBlocked("passcode"));
        assertTrue(Permissions.isBlocked("payments"));
        assertTrue(Permissions.isBlocked("calls"));
    }
}
