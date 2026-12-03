package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SemverTest {

    @Test
    public void comparesNumericPreReleaseIdentifiersWithoutOverflow() {
        assertTrue(Semver.matchesRange(
                "1.2.3-999999999999999999999999999999",
                ">=1.2.3-2"
        ));
        assertFalse(Semver.matchesRange(
                "1.2.3-2",
                ">=1.2.3-999999999999999999999999999999"
        ));
    }

    @Test
    public void comparesPreReleaseIdentifiersByLengthThenValue() {
        assertTrue(Semver.matchesRange("1.2.3-10", ">1.2.3-9"));
        assertTrue(Semver.matchesRange("1.2.3-alpha", "<1.2.3-beta"));
        assertTrue(Semver.matchesRange("1.2.3", ">1.2.3-rc.1"));
    }
}
