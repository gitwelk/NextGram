package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ThemeChangeGateTest {

    @Test
    public void identicalThemeIsPublishedOnce() {
        ThemeChangeGate gate = new ThemeChangeGate();

        assertTrue(gate.enter("Blue", false));
        assertFalse(gate.enter("Blue", false));
    }

    @Test
    public void darkModeChangeIsPublished() {
        ThemeChangeGate gate = new ThemeChangeGate();

        assertTrue(gate.enter("Blue", false));
        assertTrue(gate.enter("Blue", true));
    }

    @Test
    public void differentThemeIsPublished() {
        ThemeChangeGate gate = new ThemeChangeGate();

        assertTrue(gate.enter("Blue", false));
        assertTrue(gate.enter("Night", true));
    }

    @Test
    public void missingThemeIdIsRejected() {
        ThemeChangeGate gate = new ThemeChangeGate();

        assertFalse(gate.enter(null, false));
    }
}
