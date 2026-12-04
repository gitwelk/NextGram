package dev.nextgram.plugin.script;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.concurrent.CountDownLatch;

public class ScriptThreadTest {

    @Test
    public void completedWaitReturns() {
        ScriptThread.awaitDone(new CountDownLatch(0), 100);
    }

    @Test
    public void pendingWaitTimesOut() {
        try {
            ScriptThread.awaitDone(new CountDownLatch(1), 10);
            fail("Expected a timeout");
        } catch (IllegalStateException error) {
            assertTrue(error.getMessage().contains("timed out"));
        }
    }

    @Test
    public void interruptedWaitRestoresFlag() {
        Thread.currentThread().interrupt();
        try {
            ScriptThread.awaitDone(new CountDownLatch(1), 1_000);
            fail("Expected an interruption");
        } catch (IllegalStateException error) {
            assertTrue(error.getMessage().contains("interrupted"));
        } finally {
            assertTrue(Thread.interrupted());
        }
    }
}
