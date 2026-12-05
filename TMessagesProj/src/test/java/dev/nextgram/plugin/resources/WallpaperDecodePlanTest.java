package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class WallpaperDecodePlanTest {

    @Test
    public void rejectsUnreadableDimensions() {
        assertFalse(WallpaperDecodePlan.isUsable(0, 0));
        assertFalse(WallpaperDecodePlan.isUsable(-1, 100));
        assertFalse(WallpaperDecodePlan.isUsable(100, 0));
        assertTrue(WallpaperDecodePlan.isUsable(1, 1));
    }

    @Test
    public void samplesOversizedBoundsWithinLimit() {
        assertEquals(1, WallpaperDecodePlan.sampleSize(1024, 1024, 4096));
        assertEquals(2, WallpaperDecodePlan.sampleSize(8192, 4096, 4096));
        assertEquals(4, WallpaperDecodePlan.sampleSize(16384, 16384, 4096));
    }
}
