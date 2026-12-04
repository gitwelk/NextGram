package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import dev.nextgram.plugin.v1.PermissionDeniedException;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.capabilities.ActionType;
import dev.nextgram.plugin.v1.capabilities.DeleteMode;
import dev.nextgram.plugin.v1.capabilities.MediaKind;
import dev.nextgram.plugin.v1.capabilities.MediaSource;
import dev.nextgram.plugin.v1.capabilities.Origin;
import dev.nextgram.plugin.v1.capabilities.SendMediaRequest;
import dev.nextgram.plugin.v1.capabilities.SendTextRequest;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public class PluginMessagesCapabilityTest {

    @Test
    public void textLengthUsesUtf16Units() {
        assertTrue(CapabilityValidation.validText("a"));
        assertTrue(CapabilityValidation.validText(repeat('a', CapabilityValidation.TEXT_MAX)));
        assertFalse(CapabilityValidation.validText(""));
        assertFalse(CapabilityValidation.validText(null));
        assertFalse(CapabilityValidation.validText(repeat('a', CapabilityValidation.TEXT_MAX + 1)));
        assertTrue(CapabilityValidation.validText("\uD83D\uDE00"));
        assertFalse(CapabilityValidation.validText("\uD83D\uDE00".repeat(2049)));
    }

    @Test
    public void textErrorsCarryCode() {
        assertEquals(
                CapabilityValidation.E_INVALID_ARGUMENT,
                CapabilityValidation.resultCode(CapabilityValidation.textError("")));
        assertNull(CapabilityValidation.textError("hello"));
        assertNull(CapabilityValidation.editTextError(""));
        assertFalse(CapabilityValidation.editTextError(repeat('a', 4097)) == null);
    }

    @Test
    public void captionLengthIsBounded() {
        assertTrue(CapabilityValidation.validCaption(""));
        assertTrue(CapabilityValidation.validCaption(null));
        assertTrue(CapabilityValidation.validCaption(repeat('a', CapabilityValidation.CAPTION_MAX)));
        assertFalse(CapabilityValidation.validCaption(repeat('a', CapabilityValidation.CAPTION_MAX + 1)));
    }

    @Test
    public void entityValidationRejectsBadRanges() {
        String text = "hello world";
        List<MessageEntity> valid = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.BOLD, 0, 5, null));
        assertNull(CapabilityValidation.entitiesError(text, valid));
        assertNotNull(CapabilityValidation.entitiesError(
                text, Collections.singletonList(new MessageEntity(MessageEntity.Type.BOLD, -1, 2, null))));
        assertNotNull(CapabilityValidation.entitiesError(
                text, Collections.singletonList(new MessageEntity(MessageEntity.Type.BOLD, 0, 0, null))));
        assertNotNull(CapabilityValidation.entitiesError(
                text, Collections.singletonList(new MessageEntity(MessageEntity.Type.BOLD, 6, 10, null))));
        assertNotNull(CapabilityValidation.entitiesError(
                text, Collections.singletonList(null)));
    }

    @Test
    public void entityValidationRejectsOverlap() {
        String text = "hello world";
        List<MessageEntity> overlap = Arrays.asList(
                new MessageEntity(MessageEntity.Type.BOLD, 0, 6, null),
                new MessageEntity(MessageEntity.Type.ITALIC, 5, 3, null));
        assertEquals(
                CapabilityValidation.E_INVALID_ARGUMENT,
                CapabilityValidation.resultCode(CapabilityValidation.entitiesError(text, overlap)));
    }

    @Test
    public void entityValidationAcceptsAdjacentRanges() {
        String text = "hello world";
        List<MessageEntity> adjacent = Arrays.asList(
                new MessageEntity(MessageEntity.Type.BOLD, 0, 5, null),
                new MessageEntity(MessageEntity.Type.ITALIC, 5, 5, null));
        assertNull(CapabilityValidation.entitiesError(text, adjacent));
    }

    @Test
    public void dialogValidationRejectsSecretFolderAndZero() {
        assertNull(CapabilityValidation.dialogIdError(123));
        assertNull(CapabilityValidation.dialogIdError(-123));
        assertEquals(
                CapabilityValidation.E_INVALID_ARGUMENT,
                CapabilityValidation.resultCode(CapabilityValidation.dialogIdError(0)));
        long secret = 0x4000000000000000L | 5L;
        long folder = 0x2000000000000000L | 2L;
        assertNotNull(CapabilityValidation.dialogIdError(secret));
        assertNotNull(CapabilityValidation.dialogIdError(folder));
        assertNotNull(CapabilityValidation.chatDialogIdError(55));
        assertNull(CapabilityValidation.chatDialogIdError(-55));
    }

    @Test
    public void deleteModeRequiresAdminForAll() {
        assertNull(CapabilityValidation.deleteModeError(DeleteMode.FOR_ME, false));
        assertNull(CapabilityValidation.deleteModeError(DeleteMode.FOR_ALL, true));
        assertEquals(
                CapabilityValidation.E_PERMISSION,
                CapabilityValidation.resultCode(
                        CapabilityValidation.deleteModeError(DeleteMode.FOR_ALL, false)));
        assertNotNull(CapabilityValidation.deleteModeError(null, true));
    }

    @Test
    public void destructiveActionsAreClassified() {
        assertTrue(CapabilityValidation.isDestructive(ActionType.DELETE));
        assertTrue(CapabilityValidation.isDestructive(ActionType.DELETE_FOR_ALL));
        assertFalse(CapabilityValidation.isDestructive(ActionType.SEND_TEXT));
        assertFalse(CapabilityValidation.isDestructive(ActionType.REACT));
        assertFalse(CapabilityValidation.isDestructive(ActionType.FORWARD));
        assertTrue(CapabilityValidation.isDestructiveAdmin("delete_chat"));
        assertTrue(CapabilityValidation.isDestructiveAdmin("ban_member"));
        assertFalse(CapabilityValidation.isDestructiveAdmin("pin_message"));
        assertFalse(CapabilityValidation.isDestructiveAdmin(null));
    }

    @Test
    public void scheduleAndLimitsAreClamped() {
        assertEquals(0, CapabilityValidation.scheduleDate(0));
        assertEquals(0, CapabilityValidation.scheduleDate(-5));
        assertEquals(Integer.MAX_VALUE, CapabilityValidation.scheduleDate(Long.MAX_VALUE));
        assertEquals(5, CapabilityValidation.scheduleDate(5));
        assertEquals(200, CapabilityValidation.memberLimit(1000));
        assertEquals(0, CapabilityValidation.memberLimit(0));
    }

    @Test
    public void messageIdsAreBoundedAndUnique() {
        assertNull(CapabilityValidation.messageIdsError(new int[]{1, 2, 3}));
        assertNotNull(CapabilityValidation.messageIdsError(null));
        assertNotNull(CapabilityValidation.messageIdsError(new int[0]));
        assertNotNull(CapabilityValidation.messageIdsError(new int[]{0}));
        assertNotNull(CapabilityValidation.messageIdsError(new int[]{1, 1}));
        int[] tooMany = new int[CapabilityValidation.MESSAGE_IDS_MAX + 1];
        for (int index = 0; index < tooMany.length; index++) {
            tooMany[index] = index + 1;
        }
        assertNotNull(CapabilityValidation.messageIdsError(tooMany));
    }

    @Test
    public void failedFutureCarriesCode() {
        CompletableFuture<Void> failed =
                CapabilityValidation.failed(CapabilityValidation.E_TELEGRAM, "boom");
        assertTrue(failed.isCompletedExceptionally());
        try {
            failed.join();
            fail("expected failure");
        } catch (CompletionException error) {
            assertTrue(error.getCause().getMessage().contains(CapabilityValidation.E_TELEGRAM));
        }
    }

    @Test
    public void sendTextRejectsOverlongText() {
        PluginMessagesImpl messages = new PluginMessagesImpl(allowAll());
        SendTextRequest request = SendTextRequest.builder()
                .account(0)
                .dialogId(123)
                .text(repeat('a', CapabilityValidation.TEXT_MAX + 1))
                .build();
        CompletableFuture<MessageSnapshot> result = messages.sendText(request);
        assertTrue(result.isCompletedExceptionally());
    }

    @Test
    public void sendTextRequiresAutomationPermissionForEventOrigin() {
        PluginMessagesImpl messages = new PluginMessagesImpl(allowAllExcept(Permissions.MESSAGES_AUTOMATION));
        SendTextRequest request = SendTextRequest.builder()
                .account(0)
                .dialogId(123)
                .text("hello")
                .origin(Origin.EVENT)
                .build();
        try {
            messages.sendText(request);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.MESSAGES_AUTOMATION, error.permission());
        }
    }

    @Test
    public void sendTextRequiresSendPermission() {
        PluginMessagesImpl messages = new PluginMessagesImpl(allowAllExcept(Permissions.MESSAGES_SEND));
        SendTextRequest request = SendTextRequest.builder()
                .account(0)
                .dialogId(123)
                .text("hello")
                .build();
        try {
            messages.sendText(request);
            fail("expected permission denial");
        } catch (PermissionDeniedException error) {
            assertEquals(Permissions.MESSAGES_SEND, error.permission());
        }
    }

    @Test
    public void sendMediaRejectsUnresolvableSource() {
        PluginMessagesImpl messages = new PluginMessagesImpl(allowAll());
        SendMediaRequest request = SendMediaRequest.builder()
                .account(0)
                .dialogId(123)
                .kind(MediaKind.PHOTO)
                .source(MediaSource.asset("images/photo.jpg"))
                .build();
        CompletableFuture<MessageSnapshot> result = messages.sendMedia(request);
        assertTrue(result.isCompletedExceptionally());
        try {
            result.join();
            fail("expected failure");
        } catch (CompletionException error) {
            assertTrue(error.getCause().getMessage().contains(CapabilityValidation.E_INVALID_ARGUMENT));
        }
    }

    @Test
    public void sendMediaRejectsEmptyBytes() {
        PluginMessagesImpl messages = new PluginMessagesImpl(allowAll());
        SendMediaRequest request = SendMediaRequest.builder()
                .account(0)
                .dialogId(123)
                .kind(MediaKind.DOCUMENT)
                .source(MediaSource.bytes(new byte[0], "text/plain", "a.txt"))
                .build();
        assertTrue(messages.sendMedia(request).isCompletedExceptionally());
    }

    private static String repeat(char value, int count) {
        char[] chars = new char[count];
        Arrays.fill(chars, value);
        return new String(chars);
    }

    private static PluginPermissions allowAll() {
        return new FakePermissions(Permissions.all());
    }

    private static PluginPermissions allowAllExcept(String denied) {
        java.util.Set<String> granted = new java.util.LinkedHashSet<>(Permissions.all());
        granted.remove(denied);
        return new FakePermissions(granted);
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
