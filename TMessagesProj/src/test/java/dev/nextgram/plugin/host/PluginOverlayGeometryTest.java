package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import dev.nextgram.plugin.v1.android.OverlayAnchor;

public class PluginOverlayGeometryTest {

    @Test
    public void clampsDraggedOverlayInsideContentBounds() {
        assertEquals(16, PluginOverlayGeometry.clampOrigin(
                -40, 100, 1080, 16, 16));
        assertEquals(16, PluginOverlayGeometry.clampOrigin(
                0, 100, 1080, 16, 16));
        assertEquals(964, PluginOverlayGeometry.clampOrigin(
                2000, 100, 1080, 16, 16));
        assertEquals(16, PluginOverlayGeometry.clampOrigin(
                16, 100, 1080, 16, 16));
    }

    @Test
    public void clampsToZeroWhenOverlayIsLargerThanScreen() {
        assertEquals(0, PluginOverlayGeometry.clampOrigin(10, 2000, 1080, 0, 0));
        assertEquals(20, PluginOverlayGeometry.clamp(10, 20, 5));
    }

    @Test
    public void resolvesAnchorsOnBothLayoutDirections() {
        assertEquals(32, PluginOverlayGeometry.anchorX(
                OverlayAnchor.BOTTOM_START, false, 96, 1080, 16, 16, 16));
        assertEquals(1080 - 96 - 32, PluginOverlayGeometry.anchorX(
                OverlayAnchor.BOTTOM_START, true, 96, 1080, 16, 16, 16));
        assertEquals(1080 - 96 - 32, PluginOverlayGeometry.anchorX(
                OverlayAnchor.BOTTOM_END, false, 96, 1080, 16, 16, 16));
        assertEquals(32, PluginOverlayGeometry.anchorX(
                OverlayAnchor.BOTTOM_END, true, 96, 1080, 16, 16, 16));
        assertEquals((1080 - 96) / 2, PluginOverlayGeometry.anchorX(
                OverlayAnchor.CENTER, false, 96, 1080, 0, 0, 0));
    }

    @Test
    public void anchorsRespectStatusAndNavigationInsets() {
        assertEquals(64, PluginOverlayGeometry.anchorY(
                OverlayAnchor.TOP_END, 96, 1920, 48, 48, 16));
        assertEquals(1920 - 96 - 64, PluginOverlayGeometry.anchorY(
                OverlayAnchor.BOTTOM_END, 96, 1920, 48, 48, 16));
        assertEquals((1920 - 96) / 2, PluginOverlayGeometry.anchorY(
                OverlayAnchor.CENTER, 96, 1920, 48, 48, 16));
    }
}
