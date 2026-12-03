package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MessageEventGateTest {

    @Test
    public void repeatedReceivedMessageIsSuppressed() {
        MessageEventGate gate = new MessageEventGate();

        assertTrue(gate.allowReceived(1, -100, 7));
        assertFalse(gate.allowReceived(1, -100, 7));
    }

    @Test
    public void receivedMessagesAreTrackedIndependently() {
        MessageEventGate gate = new MessageEventGate();

        assertTrue(gate.allowReceived(1, -100, 7));
        assertTrue(gate.allowReceived(2, -100, 7));
        assertTrue(gate.allowReceived(1, -200, 7));
        assertTrue(gate.allowReceived(1, -100, 8));
    }

    @Test
    public void deletedKeyIsIndependentFromReceivedKey() {
        MessageEventGate gate = new MessageEventGate();

        assertTrue(gate.allowReceived(1, -100, 7));
        assertTrue(gate.allowDeleted(1, -100, 7));
        assertFalse(gate.allowDeleted(1, -100, 7));
    }

    @Test
    public void editReplayIsSuppressedButNewEditIsPublished() {
        MessageEventGate gate = new MessageEventGate();

        assertTrue(gate.allowEdited(1, -100, 7, 1000));
        assertFalse(gate.allowEdited(1, -100, 7, 1000));
        assertTrue(gate.allowEdited(1, -100, 7, 1001));
    }

    @Test
    public void oldestKeyIsEvictedAtCapacity() {
        MessageEventGate gate = new MessageEventGate();

        for (int messageId = 0; messageId < MessageEventGate.CAPACITY; messageId++) {
            assertTrue(gate.allowReceived(1, -100, messageId));
        }
        assertTrue(gate.allowReceived(1, -100, MessageEventGate.CAPACITY));

        assertTrue(gate.allowReceived(1, -100, 0));
    }
}
