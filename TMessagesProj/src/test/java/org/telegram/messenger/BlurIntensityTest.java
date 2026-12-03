package org.telegram.messenger;

import static org.junit.Assert.assertEquals;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class BlurIntensityTest {

    @Before
    public void setUp() {
        BlurIntensity.resetAll();
    }

    @After
    public void tearDown() {
        BlurIntensity.resetAll();
    }

    @Test
    public void defaultStrengthKeepsTheOriginalScale() {
        assertEquals(BlurIntensity.DEFAULT_STRENGTH, BlurIntensity.strength());
        assertEquals(1f, BlurIntensity.scale(), 0.0001f);
    }

    @Test
    public void percentMapsToTheBlurScale() {
        BlurIntensity.setStrength("dev.test", 100);
        assertEquals(2f, BlurIntensity.scale(), 0.0001f);

        BlurIntensity.setStrength("dev.test", 1);
        assertEquals(0.02f, BlurIntensity.scale(), 0.0001f);

        BlurIntensity.setStrength("dev.test", 75);
        assertEquals(1.5f, BlurIntensity.scale(), 0.0001f);
    }

    @Test
    public void valuesOutsideTheRangeAreClamped() {
        BlurIntensity.setStrength("dev.test", 0);
        assertEquals(BlurIntensity.MIN_STRENGTH, BlurIntensity.strength());

        BlurIntensity.setStrength("dev.test", 500);
        assertEquals(BlurIntensity.MAX_STRENGTH, BlurIntensity.strength());
    }

    @Test
    public void onlyTheCurrentOwnerCanResetTheValue() {
        BlurIntensity.setStrength("dev.first", 80);
        BlurIntensity.reset("dev.second");
        assertEquals(80, BlurIntensity.strength());

        BlurIntensity.reset("dev.first");
        assertEquals(BlurIntensity.DEFAULT_STRENGTH, BlurIntensity.strength());
    }
}
