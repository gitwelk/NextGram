package dev.nextgram.plugin.v1.testing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.host.AppearanceHost;
import dev.nextgram.plugin.v1.host.DeletedMessagesHost;
import dev.nextgram.plugin.v1.host.FontHost;
import dev.nextgram.plugin.v1.host.PrivacyHost;
import dev.nextgram.plugin.v1.host.TransferSpeedHost;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;
import dev.nextgram.plugin.v1.snapshots.UserSnapshot;

public class FakePluginContextTest {

    @Test
    public void enforcesPermissionsAndStoresValues() {
        FakePluginContext ctx = FakePluginContext.builder()
                .permissions(Permissions.USERS_READ, Permissions.CHATS_READ, Permissions.TELEGRAM_ACTIONS)
                .build();
        ctx.users().add(TestFixtures.user(1L, "Alice", "alice"));
        ctx.chats().add(TestFixtures.dialog(0, -100L, "Team"));

        UserSnapshot user = ctx.users().getUser(0, 1L);
        assertNotNull(user);
        assertEquals("Alice", user.displayName());

        ctx.chats().pinDialog(0, -100L, true).join();
        DialogSnapshot dialog = ctx.chats().getDialog(0, -100L);
        assertTrue(dialog.pinned());

        try {
            ctx.messages().getMessages(0, -100L, 10, 0);
            fail("Expected PermissionDeniedException");
        } catch (PermissionDeniedException expected) {
            assertEquals(Permissions.MESSAGES_READ, expected.permission());
        }
    }

    @Test
    public void exposesPlatformHostFakes() {
        FakePluginContext ctx = FakePluginContext.builder()
                .permissions(
                        Permissions.UI_APPEARANCE,
                        Permissions.PRIVACY_CONTROL,
                        Permissions.TRANSFER_SPEED,
                        Permissions.MESSAGES_DELETED,
                        Permissions.UI_RESOURCES)
                .build();

        AppearanceHost appearance = ctx.require(AppearanceHost.class);
        appearance.setAvatarShape(AppearanceHost.AVATAR_SHAPE_SQUIRCLE);
        assertEquals(AppearanceHost.AVATAR_SHAPE_SQUIRCLE, appearance.avatarShape());

        PrivacyHost privacy = ctx.require(PrivacyHost.class);
        privacy.setHideTyping(true);
        assertTrue(privacy.hideTyping());

        TransferSpeedHost speed = ctx.require(TransferSpeedHost.class);
        speed.setDownloadBoostLevel(4);
        speed.setDownloadBoostEnabled(true);
        assertTrue(speed.downloadBoostEnabled());
        assertEquals(4, speed.downloadBoostLevel());

        DeletedMessagesHost vault = ctx.require(DeletedMessagesHost.class);
        assertEquals(0, vault.stats().count());

        FontHost font = ctx.require(FontHost.class);
        assertFalse(font.hasStoredFont());
        font.applyFromUri("content://font.ttf").join();
        assertTrue(font.hasStoredFont());
    }
}
