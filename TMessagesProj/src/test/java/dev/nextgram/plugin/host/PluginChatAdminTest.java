package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ChatAdminRights;
import dev.nextgram.plugin.v1.capabilities.ChatBannedRights;

public class PluginChatAdminTest {

    @Test
    public void destructiveAdminActionsAreClassified() {
        assertTrue(CapabilityValidation.isDestructiveAdmin("delete_for_all"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("kick_member"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("ban_member"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("restrict_member"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("promote_member"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("demote_member"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("set_title"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("set_description"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("set_photo"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("set_slow_mode"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("revoke_invite_link"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("clear_history"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("delete_chat"));
        assertFalse(CapabilityValidation.isDestructiveAdmin("pin_message"));
        assertFalse(CapabilityValidation.isDestructiveAdmin("get_invite_links"));
    }

    @Test
    public void confirmationTracksActionAndDialog() {
        PluginChatAdminImpl.DestructiveConfirmation confirmation =
                new PluginChatAdminImpl.DestructiveConfirmation();
        assertFalse(confirmation.isConfirmed("delete_chat", -1));
        confirmation.confirm("delete_chat", -1);
        assertTrue(confirmation.isConfirmed("delete_chat", -1));
        assertFalse(confirmation.isConfirmed("delete_chat", -2));
        assertFalse(confirmation.isConfirmed("clear_history", -1));
        confirmation.revoke("delete_chat", -1);
        assertFalse(confirmation.isConfirmed("delete_chat", -1));
        confirmation.confirm("delete_chat", -1);
        confirmation.clear();
        assertFalse(confirmation.isConfirmed("delete_chat", -1));
        assertFalse(confirmation.isConfirmed(null, -1));
        confirmation.confirm(null, -1);
        confirmation.revoke(null, -1);
    }

    @Test
    public void adminRequiresAdminPermission() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(denyAll(), null, "test.plugin");
        try {
            admin.deleteMessagesForAll(0, -123, 1);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.CHATS_ADMIN, error.permission());
        }
    }

    @Test
    public void automationOriginRequiresConfirmationForDestructiveActions() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        admin.setAutomationOrigin(true);
        CompletableFuture<Void> result = admin.setTitle(0, -123, "Title");
        assertTrue(result.isCompletedExceptionally());
        assertCode(result, CapabilityValidation.E_CONFIRMATION_REQUIRED);
    }

    @Test
    public void automationOriginAllowsNonDestructiveCalls() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        admin.setAutomationOrigin(true);
        CompletableFuture<?> result = admin.createInviteLink(0, -123, null);
        assertTrue(result.isCompletedExceptionally());
        assertCode(result, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void confirmUnblocksDestructiveActionValidation() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        admin.setAutomationOrigin(true);
        admin.confirmation().confirm("set_title", -123);
        CompletableFuture<Void> result = admin.setTitle(0, -123, "");
        assertTrue(result.isCompletedExceptionally());
        assertCode(result, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void manualCallsSkipConfirmation() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        CompletableFuture<Void> result = admin.setTitle(0, -123, "");
        assertTrue(result.isCompletedExceptionally());
        assertCode(result, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void secretAndFolderDialogsAreRejected() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        long secret = 0x4000000000000000L | 7L;
        CompletableFuture<Void> result = admin.clearHistory(0, secret);
        assertTrue(result.isCompletedExceptionally());
        assertCode(result, CapabilityValidation.E_INVALID_ARGUMENT);
        CompletableFuture<Void> userDialog = admin.deleteMessagesForAll(0, 55, 1);
        assertTrue(userDialog.isCompletedExceptionally());
        assertCode(userDialog, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void invalidMessageIdsAreRejected() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        CompletableFuture<Void> empty = admin.deleteMessagesForAll(0, -123);
        assertTrue(empty.isCompletedExceptionally());
        assertCode(empty, CapabilityValidation.E_INVALID_ARGUMENT);
        CompletableFuture<Void> duplicate = admin.deleteMessagesForAll(0, -123, 1, 1);
        assertTrue(duplicate.isCompletedExceptionally());
        assertCode(duplicate, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void invalidMemberRightsAreRejected() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        CompletableFuture<Void> promote = admin.promoteMember(0, -123, 7, null);
        assertTrue(promote.isCompletedExceptionally());
        assertCode(promote, CapabilityValidation.E_INVALID_ARGUMENT);
        CompletableFuture<Void> restrict = admin.restrictMember(0, -123, 7, null);
        assertTrue(restrict.isCompletedExceptionally());
        assertCode(restrict, CapabilityValidation.E_INVALID_ARGUMENT);
        admin.setAutomationOrigin(true);
        CompletableFuture<Void> promoteValid = admin.promoteMember(
                0, -123, 7, ChatAdminRights.builder().pinMessages(true).build());
        assertTrue(promoteValid.isCompletedExceptionally());
        assertCode(promoteValid, CapabilityValidation.E_CONFIRMATION_REQUIRED);
        CompletableFuture<Void> restrictValid = admin.restrictMember(
                0, -123, 7, ChatBannedRights.builder().sendMessages(true).build());
        assertTrue(restrictValid.isCompletedExceptionally());
        assertCode(restrictValid, CapabilityValidation.E_CONFIRMATION_REQUIRED);
    }

    @Test
    public void invalidInviteLinkRequestsAreRejected() {
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), null, "test.plugin");
        CompletableFuture<?> create = admin.createInviteLink(0, -123, null);
        assertTrue(create.isCompletedExceptionally());
        assertCode(create, CapabilityValidation.E_INVALID_ARGUMENT);
        CompletableFuture<Void> revoke = admin.revokeInviteLink(0, -123, "");
        assertTrue(revoke.isCompletedExceptionally());
        assertCode(revoke, CapabilityValidation.E_INVALID_ARGUMENT);
    }

    @Test
    public void auditRecordsFailures() {
        PluginAuditLog audit = new PluginAuditLog();
        PluginChatAdminImpl admin = new PluginChatAdminImpl(allowAll(), audit, "test.plugin");
        admin.setAutomationOrigin(true);
        assertCode(admin.setTitle(0, -123, "Title"), CapabilityValidation.E_CONFIRMATION_REQUIRED);
        assertEquals(1, audit.entries("test.plugin").size());
        assertEquals("set_title", audit.entries("test.plugin").get(0).action());
        assertEquals(
                CapabilityValidation.E_CONFIRMATION_REQUIRED,
                audit.entries("test.plugin").get(0).result());
    }

    private static void assertCode(CompletableFuture<?> future, String code) {
        try {
            future.join();
            fail("expected failure");
        } catch (CompletionException error) {
            assertTrue(error.getCause().getMessage().contains(code));
        }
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
