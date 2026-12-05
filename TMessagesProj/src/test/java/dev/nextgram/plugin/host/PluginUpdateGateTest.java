package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.events.ChatMemberEvent;

public class PluginUpdateGateTest {

    @Test
    public void pinnedReplayAtSamePtsIsSuppressed() {
        PluginUpdateGate gate = new PluginUpdateGate();

        assertTrue(gate.allowPinned(1, 100L, 7, true, 42));
        assertFalse(gate.allowPinned(1, 100L, 7, true, 42));
        assertTrue(gate.allowPinned(1, 100L, 7, false, 43));
        assertTrue(gate.allowPinned(2, 100L, 7, true, 42));
    }

    @Test
    public void readReplayAtSamePtsIsSuppressed() {
        PluginUpdateGate gate = new PluginUpdateGate();

        assertTrue(gate.allowRead(1, 100L, 42, 77));
        assertFalse(gate.allowRead(1, 100L, 42, 77));
        assertTrue(gate.allowRead(1, 100L, 43, 77));
    }

    @Test
    public void reactionReplayIsSuppressedInsideTheWindow() {
        PluginUpdateGate gate = new PluginUpdateGate();

        assertTrue(gate.allowReaction(1, 100L, 7, 55, 1000L));
        assertFalse(gate.allowReaction(1, 100L, 7, 55, 2000L));
        assertTrue(gate.allowReaction(1, 100L, 7, 55, 1000L + PluginUpdateGate.REACTION_WINDOW_MS));
    }

    @Test
    public void memberAndAdminReplaysAreSuppressedByVersion() {
        PluginUpdateGate gate = new PluginUpdateGate();

        assertTrue(gate.allowMember(1, 100L, 5L, ChatMemberEvent.Change.JOINED.ordinal(), 9));
        assertFalse(gate.allowMember(1, 100L, 5L, ChatMemberEvent.Change.JOINED.ordinal(), 9));
        assertTrue(gate.allowMember(1, 100L, 5L, ChatMemberEvent.Change.JOINED.ordinal(), 10));

        assertTrue(gate.allowAdmin(1, 100L, 5L, 9, 1));
        assertFalse(gate.allowAdmin(1, 100L, 5L, 9, 1));
        assertTrue(gate.allowAdmin(1, 100L, 5L, 10, 1));
    }
}
