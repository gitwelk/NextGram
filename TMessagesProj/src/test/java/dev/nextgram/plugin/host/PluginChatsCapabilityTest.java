package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.CreateChannelRequest;
import dev.nextgram.plugin.v1.capabilities.CreateGroupRequest;
import dev.nextgram.plugin.v1.snapshots.DialogSnapshot;

public class PluginChatsCapabilityTest {

    @Test
    public void titleIsBounded() {
        assertNull(CapabilityValidation.titleError("Group"));
        assertNotNull(CapabilityValidation.titleError(""));
        assertNotNull(CapabilityValidation.titleError(null));
        assertNull(CapabilityValidation.titleError(repeat('a', CapabilityValidation.TITLE_MAX)));
        assertNotNull(CapabilityValidation.titleError(repeat('a', CapabilityValidation.TITLE_MAX + 1)));
    }

    @Test
    public void aboutIsBounded() {
        assertNull(CapabilityValidation.aboutError(null));
        assertNull(CapabilityValidation.aboutError(""));
        assertNull(CapabilityValidation.aboutError(repeat('a', CapabilityValidation.ABOUT_MAX)));
        assertNotNull(CapabilityValidation.aboutError(repeat('a', CapabilityValidation.ABOUT_MAX + 1)));
    }

    @Test
    public void userIdsAreBounded() {
        assertNull(CapabilityValidation.userIdsError(new long[]{1, 2, 3}));
        assertNull(CapabilityValidation.userIdsError(new long[0]));
        assertNotNull(CapabilityValidation.userIdsError(new long[]{0}));
        assertNotNull(CapabilityValidation.userIdsError(new long[]{-1}));
        long[] tooMany = new long[CapabilityValidation.USER_IDS_MAX + 1];
        for (int index = 0; index < tooMany.length; index++) {
            tooMany[index] = index + 1L;
        }
        assertNotNull(CapabilityValidation.userIdsError(tooMany));
    }

    @Test
    public void memberLimitIsBounded() {
        assertEquals(0, CapabilityValidation.memberLimit(-1));
        assertEquals(0, CapabilityValidation.memberLimit(0));
        assertEquals(1, CapabilityValidation.memberLimit(1));
        assertEquals(CapabilityValidation.MEMBERS_MAX, CapabilityValidation.memberLimit(10_000));
    }

    @Test
    public void joinRequiresJoinPermission() {
        PluginChatsImpl chats = new PluginChatsImpl(denyAll());
        try {
            chats.join(0, -123);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.CHATS_JOIN, error.permission());
        }
    }

    @Test
    public void getMembersRequiresMembersPermission() {
        PluginChatsImpl chats = new PluginChatsImpl(denyAll());
        try {
            chats.getMembers(0, -123, 10, 0);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.CHATS_MEMBERS_READ, error.permission());
        }
    }

    @Test
    public void createGroupRejectsInvalidTitle() {
        PluginChatsImpl chats = new PluginChatsImpl(allowAll());
        CreateGroupRequest request = CreateGroupRequest.builder()
                .title("")
                .userIds(new long[]{1})
                .build();
        CompletableFuture<DialogSnapshot> result = chats.createGroup(request);
        assertTrue(result.isCompletedExceptionally());
    }

    @Test
    public void createGroupRejectsInvalidUserIds() {
        PluginChatsImpl chats = new PluginChatsImpl(allowAll());
        CreateGroupRequest request = CreateGroupRequest.builder()
                .title("Group")
                .userIds(new long[]{0})
                .build();
        assertTrue(chats.createGroup(request).isCompletedExceptionally());
    }

    @Test
    public void createChannelRejectsInvalidAbout() {
        PluginChatsImpl chats = new PluginChatsImpl(allowAll());
        CreateChannelRequest request = CreateChannelRequest.builder()
                .title("Channel")
                .about(repeat('a', CapabilityValidation.ABOUT_MAX + 1))
                .build();
        CompletableFuture<DialogSnapshot> result = chats.createChannel(request);
        assertTrue(result.isCompletedExceptionally());
    }

    @Test
    public void createChannelRequiresCreatePermission() {
        PluginChatsImpl chats = new PluginChatsImpl(denyAll());
        CreateChannelRequest request = CreateChannelRequest.builder()
                .title("Channel")
                .build();
        try {
            chats.createChannel(request);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.CHATS_CREATE, error.permission());
        }
    }

    private static String repeat(char value, int count) {
        char[] chars = new char[count];
        java.util.Arrays.fill(chars, value);
        return new String(chars);
    }

    private static PluginPermissions allowAll() {
        return new FakePermissions(Permissions.all());
    }

    private static PluginPermissions denyAll() {
        return new FakePermissions(new LinkedHashSet<>());
    }

    private static final class FakePermissions implements PluginPermissions {

        private final Set<String> granted;

        FakePermissions(Set<String> granted) {
            this.granted = granted;
        }

        @Override
        public boolean isGranted(String permission) {
            return granted.contains(permission);
        }

        @Override
        public void require(String permission) {
            if (!granted.contains(permission)) {
                throw new PermissionDeniedException(permission);
            }
        }

        @Override
        public Set<String> granted() {
            return granted;
        }
    }
}
