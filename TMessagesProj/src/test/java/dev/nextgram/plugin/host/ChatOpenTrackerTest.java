package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChatOpenTrackerTest {

    @Test
    public void openAndCloseArePairedOnce() {
        ChatOpenTracker tracker = new ChatOpenTracker();

        assertTrue(tracker.markOpened());
        assertFalse(tracker.markOpened());
        assertTrue(tracker.markClosed());
        assertFalse(tracker.markClosed());
    }

    @Test
    public void reopenedChatCanOpenAgain() {
        ChatOpenTracker tracker = new ChatOpenTracker();

        assertTrue(tracker.markOpened());
        assertTrue(tracker.markClosed());
        assertTrue(tracker.markOpened());
        assertTrue(tracker.markClosed());
    }
}
