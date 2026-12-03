package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BootAttemptsTest {

    @Test
    public void cleanBootResetsFailures() {
        assertEquals(0, BootAttempts.failuresAfterBoot(false, 5, true));
    }

    @Test
    public void interruptedBootIncrementsFailures() {
        assertEquals(1, BootAttempts.failuresAfterBoot(true, 0, true));
        assertEquals(3, BootAttempts.failuresAfterBoot(true, 2, true));
    }

    @Test
    public void externalCodeDisabledIgnoresInterruptedBoot() {
        assertEquals(0, BootAttempts.failuresAfterBoot(true, 4, false));
        assertFalse(BootAttempts.shouldEnterSafeMode(0));
    }

    @Test
    public void twoInterruptedBootsEnterSafeMode() {
        assertFalse(BootAttempts.shouldEnterSafeMode(1));
        assertTrue(BootAttempts.shouldEnterSafeMode(2));
    }
}
