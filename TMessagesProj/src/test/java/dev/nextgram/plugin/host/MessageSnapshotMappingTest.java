package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.ui.PluginMessageSnapshots;
import dev.nextgram.plugin.v1.snapshots.MessageEntity;
import dev.nextgram.plugin.v1.snapshots.MessageKind;
import dev.nextgram.plugin.v1.snapshots.MessageSnapshot;

public class MessageSnapshotMappingTest {

    @Test
    public void snapshotPreservesMappingFields() {
        List<MessageEntity> entities = Collections.singletonList(
                new MessageEntity(MessageEntity.Type.BOLD, 0, 5, null));

        MessageSnapshot snapshot = PluginMessageSnapshots.create(
                2, -100, 7, 1000, 42, "Alice", true, MessageKind.PHOTO,
                "hello", "caption", entities, true);

        assertEquals(2, snapshot.account());
        assertEquals(-100, snapshot.dialogId());
        assertEquals(7, snapshot.messageId());
        assertEquals(1000, snapshot.date());
        assertEquals(42, snapshot.senderId());
        assertEquals("Alice", snapshot.senderName());
        assertTrue(snapshot.outgoing());
        assertEquals(MessageKind.PHOTO, snapshot.kind());
        assertEquals("hello", snapshot.text());
        assertEquals("caption", snapshot.caption());
        assertEquals(1, snapshot.entities().size());
        assertTrue(snapshot.secret());
        assertEquals(0, snapshot.replyToMessageId());
    }

    @Test
    public void snapshotPreservesReplyTarget() {
        MessageSnapshot snapshot = PluginMessageSnapshots.create(
                1, -100, 9, 1000, 42, "Alice", false, MessageKind.TEXT,
                "hello", null, null, false, 7);

        assertEquals(7, snapshot.replyToMessageId());
    }

    @Test
    public void snapshotToleratesMissingValues() {
        MessageSnapshot snapshot = PluginMessageSnapshots.create(
                0, 5, 1, 0, 0, null, false, null, null, null, null, false);

        assertEquals("", snapshot.senderName());
        assertEquals(MessageKind.OTHER, snapshot.kind());
        assertNull(snapshot.text());
        assertNull(snapshot.caption());
        assertTrue(snapshot.entities().isEmpty());
        assertFalse(snapshot.secret());
    }

    @Test
    public void minimalSnapshotCarriesOnlyIdentity() {
        MessageSnapshot snapshot = PluginMessageSnapshots.minimal(1, -5, 9);

        assertEquals(1, snapshot.account());
        assertEquals(-5, snapshot.dialogId());
        assertEquals(9, snapshot.messageId());
        assertEquals(0, snapshot.date());
        assertEquals(0, snapshot.senderId());
        assertEquals("", snapshot.senderName());
        assertFalse(snapshot.outgoing());
        assertEquals(MessageKind.OTHER, snapshot.kind());
        assertEquals("", snapshot.text());
        assertNull(snapshot.caption());
        assertTrue(snapshot.entities().isEmpty());
        assertFalse(snapshot.secret());
    }
}
