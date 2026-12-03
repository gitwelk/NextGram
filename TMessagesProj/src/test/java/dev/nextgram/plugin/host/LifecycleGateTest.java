package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LifecycleGateTest {

    @Test
    public void startAndStopArePairedOnce() {
        LifecycleGate gate = new LifecycleGate();

        assertTrue(gate.enterStarted());
        assertFalse(gate.enterStarted());
        assertTrue(gate.isStarted());

        assertTrue(gate.enterStopped());
        assertFalse(gate.enterStopped());
        assertFalse(gate.isStarted());
    }

    @Test
    public void foregroundReturnStartsAgain() {
        LifecycleGate gate = new LifecycleGate();

        assertTrue(gate.enterStarted());
        assertTrue(gate.enterStopped());
        assertTrue(gate.enterStarted());
        assertTrue(gate.isStarted());
    }
}
