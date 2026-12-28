/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PermissionsTest {

    @Test
    public void exposesNewCapabilityPermissions() {
        String[] added = {
                Permissions.PRIVACY_CONTROL,
                Permissions.TRANSFER_SPEED,
                Permissions.UI_RESOURCES,
                Permissions.UI_STRINGS,
                Permissions.MESSAGES_REACT,
                Permissions.MESSAGES_AUTOMATION,
                Permissions.MESSAGES_DELETED,
                Permissions.PROTECTED_CONTENT,
                Permissions.CHATS_MEMBERS_READ,
                Permissions.CHATS_CREATE,
                Permissions.CHATS_JOIN,
                Permissions.CHATS_ADMIN,
                Permissions.INTERNAL_ACCESS,
                Permissions.MEDIA_PLAYBACK,
                Permissions.MEDIA_RECORD,
                Permissions.MEDIA_CAMERA,
                Permissions.MEDIA_TTS,
                Permissions.FILES_READ,
                Permissions.FILES_WRITE,
                Permissions.CLIPBOARD_READ,
                Permissions.CLIPBOARD_WRITE,
                Permissions.LOCATION
        };
        for (String permission : added) {
            assertTrue(permission, Permissions.isKnown(permission));
            if (Permissions.risk(permission) == Permissions.Risk.LOW) {
                assertTrue(permission, Permissions.isDefaultGranted(permission));
            } else {
                assertFalse(permission, Permissions.isDefaultGranted(permission));
            }
            assertTrue(permission, Permissions.requiresMinHost(permission));
        }
    }

    @Test
    public void raisesMediaWriteRiskAndKeepsCriticalGrantsOff() {
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.MEDIA_WRITE));
        assertEquals(Permissions.Risk.LOW, Permissions.risk(Permissions.MEDIA_PLAYBACK));
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.MEDIA_RECORD));
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.MEDIA_CAMERA));
        assertEquals(Permissions.Risk.LOW, Permissions.risk(Permissions.MEDIA_TTS));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.CHATS_ADMIN));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.MESSAGES_AUTOMATION));
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.MESSAGES_DELETED));
        assertEquals(Permissions.Risk.CRITICAL, Permissions.risk(Permissions.PROTECTED_CONTENT));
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
