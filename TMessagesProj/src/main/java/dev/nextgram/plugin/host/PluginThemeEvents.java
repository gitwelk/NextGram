package dev.nextgram.plugin.host;

import dev.nextgram.plugin.ui.PluginScreenSeams;
import dev.nextgram.plugin.v1.events.ThemeChangedEvent;

public final class PluginThemeEvents {

    private static final String APPEARANCE_PREFIX = "plugin-appearance:";
    private static final ThemeChangeGate gate = new ThemeChangeGate();

    private PluginThemeEvents() {
    }

    public static void onThemeApplied(String themeId, boolean dark, boolean save) {
        if (!save || themeId == null || themeId.isEmpty()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        if (themeId.startsWith(APPEARANCE_PREFIX)) {
            gate.enter(themeId, dark);
            return;
        }
        if (!gate.enter(themeId, dark)) {
            return;
        }
        runtime.publish(new ThemeChangedEvent(themeId, dark, System.currentTimeMillis()));
        PluginOverlayRuntime.onThemeChanged();
        PluginScreenSeams.onThemeChanged();
    }
}
