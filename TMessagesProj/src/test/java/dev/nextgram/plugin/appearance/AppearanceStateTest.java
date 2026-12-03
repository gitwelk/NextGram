package dev.nextgram.plugin.appearance;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class AppearanceStateTest {

    private static final String PLUGIN_A = "dev.example.one";
    private static final String PLUGIN_B = "dev.example.two";
    private static final String APPEARANCE_A = "plugin-appearance:dev.example.one.attheme";

    @Test
    public void activateStoresProviderAndCustomColors() {
        AppearanceState state = new AppearanceState();

        assertNull(state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233)));

        assertEquals(PLUGIN_A, state.activePluginId());
        assertEquals("Blue", state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertTrue(state.isActive(PLUGIN_A));
        assertTrue(state.hasActive());
        assertEquals(0xFF112233, state.customColor(PLUGIN_A, "brand", 0));
        assertEquals(0xFF000000, state.customColor(PLUGIN_B, "brand", 0xFF000000));
    }

    @Test
    public void reapplyKeepsRestoreTargetAndBase() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        state.activate(PLUGIN_A, APPEARANCE_A, colors("brand", 0xFF445566));

        assertEquals(PLUGIN_A, state.activePluginId());
        assertEquals("Blue", state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertEquals(0xFF445566, state.customColor(PLUGIN_A, "brand", 0));
    }

    @Test
    public void switchingProviderRestoresImmediatelyPreviousTheme() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        String previous = state.activate(PLUGIN_B, APPEARANCE_A, colors("brand", 0xFF445566));

        assertEquals(PLUGIN_A, previous);
        assertEquals(PLUGIN_B, state.activePluginId());
        assertEquals(APPEARANCE_A, state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertFalse(state.isActive(PLUGIN_A));
        assertEquals(0xFF112233, state.customColors(PLUGIN_A).get("brand").intValue());
        assertEquals(0xFF445566, state.customColor(PLUGIN_B, "brand", 0));
    }

    @Test
    public void switchingProviderKeepsPreviousCustomColors() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        state.activate(PLUGIN_B, APPEARANCE_A, colors("brand", 0xFF445566));

        assertEquals(0xFF112233, state.customColors(PLUGIN_A).get("brand").intValue());
        assertEquals(0xFF445566, state.customColors(PLUGIN_B).get("brand").intValue());
    }

    @Test
    public void resetAfterSwitchRestoresPreviousProvider() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));
        state.activate(PLUGIN_B, APPEARANCE_A, colors("brand", 0xFF445566));

        String previousKey = state.previousThemeKey();
        String baseKey = state.baseThemeKey();
        Map<String, Integer> previousColors = state.customColors(PLUGIN_A);
        assertEquals(APPEARANCE_A, previousKey);
        assertEquals("Blue", baseKey);

        assertEquals(APPEARANCE_A, state.deactivate());
        assertNull(state.activePluginId());
        assertTrue(state.customColors(PLUGIN_B).isEmpty());

        state.activate(PLUGIN_A, baseKey, previousColors);

        assertEquals(PLUGIN_A, state.activePluginId());
        assertEquals("Blue", state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertEquals(0xFF112233, state.customColor(PLUGIN_A, "brand", 0));
    }

    @Test
    public void deactivateRestoresPreviousAndClearsActiveCustomColors() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        String restoreKey = state.deactivate();

        assertEquals("Blue", restoreKey);
        assertNull(state.activePluginId());
        assertFalse(state.hasActive());
        assertEquals(0, state.customColor(PLUGIN_A, "brand", 0));
        assertTrue(state.customColors(PLUGIN_A).isEmpty());
    }

    @Test
    public void deactivateIfActiveIgnoresOtherPlugin() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertNull(state.deactivateIfActive(PLUGIN_B));
        assertEquals(PLUGIN_A, state.activePluginId());

        assertEquals("Blue", state.deactivateIfActive(PLUGIN_A));
        assertNull(state.activePluginId());
    }

    @Test
    public void safeModeRestoresAndClearsEverything() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertEquals("Blue", state.safeMode());

        assertNull(state.activePluginId());
        assertNull(state.previousThemeKey());
        assertNull(state.baseThemeKey());
        assertTrue(state.customColors(PLUGIN_A).isEmpty());
    }

    @Test
    public void safeModeWithoutActiveAppearanceKeepsNoRestoreKey() {
        AppearanceState state = new AppearanceState();
        state.setCustomColors(PLUGIN_A, colors("brand", 0xFF112233));

        assertNull(state.safeMode());

        assertNull(state.activePluginId());
        assertNull(state.previousThemeKey());
        assertNull(state.baseThemeKey());
        assertTrue(state.customColors(PLUGIN_A).isEmpty());
    }

    @Test
    public void bootResetsUnusableProvider() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertEquals("Blue", state.boot(false));
        assertNull(state.activePluginId());
        assertTrue(state.customColors(PLUGIN_A).isEmpty());
    }

    @Test
    public void bootClearsStaleCurrentTheme() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertEquals("Blue", state.boot(true, false));

        assertNull(state.activePluginId());
        assertNull(state.previousThemeKey());
        assertNull(state.baseThemeKey());
        assertFalse(state.hasActive());
    }

    @Test
    public void bootKeepsUsableCurrentProvider() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertNull(state.boot(true, true));

        assertEquals(PLUGIN_A, state.activePluginId());
        assertEquals("Blue", state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertEquals(0xFF112233, state.customColor(PLUGIN_A, "brand", 0));
    }

    @Test
    public void failedApplyLeavesActiveProviderUntouched() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        assertEquals(PLUGIN_A, state.activePluginId());
        assertEquals("Blue", state.previousThemeKey());
        assertEquals("Blue", state.baseThemeKey());
        assertEquals(0xFF112233, state.customColor(PLUGIN_A, "brand", 0));
        assertTrue(state.customColors(PLUGIN_B).isEmpty());
    }

    @Test
    public void clearRemovesAllState() {
        AppearanceState state = new AppearanceState();
        state.activate(PLUGIN_A, "Blue", colors("brand", 0xFF112233));

        state.clear();

        assertNull(state.activePluginId());
        assertNull(state.previousThemeKey());
        assertNull(state.baseThemeKey());
        assertTrue(state.customColors(PLUGIN_A).isEmpty());
    }

    private static Map<String, Integer> colors(String key, int color) {
        Map<String, Integer> colors = new LinkedHashMap<>();
        colors.put(key, color);
        return Collections.unmodifiableMap(colors);
    }
}
