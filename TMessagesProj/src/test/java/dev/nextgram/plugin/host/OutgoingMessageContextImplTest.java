package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import dev.nextgram.plugin.v1.snapshots.MessageEntity;

public class OutgoingMessageContextImplTest {

    @Test
    public void mutatesTextAndEntities() {
        List<MessageEntity> entities = new ArrayList<>();
        entities.add(new MessageEntity(MessageEntity.Type.BOLD, 0, 4, null));
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(1, 42L, "hello", entities);

        entities.clear();
        context.setText("world");
        context.setEntities(Arrays.asList(
                new MessageEntity(MessageEntity.Type.ITALIC, 1, 2, null)));

        assertEquals(1, context.account());
        assertEquals(42L, context.dialogId());
        assertEquals("world", context.text());
        assertEquals(1, context.entities().size());
        assertEquals(MessageEntity.Type.ITALIC, context.entities().get(0).type());
        assertFalse(context.isCancelled());
    }

    @Test
    public void cancellationIsSticky() {
        OutgoingMessageContextImpl context = new OutgoingMessageContextImpl(0, -1L, "text", null);

        assertTrue(context.entities().isEmpty());
        context.cancel();

        assertTrue(context.isCancelled());
    }
}
