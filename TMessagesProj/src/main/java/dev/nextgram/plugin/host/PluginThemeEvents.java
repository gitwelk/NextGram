package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.events.ThemeChangedEvent;

public final class PluginThemeEvents {

    private static final ThemeChangeGate gate = new ThemeChangeGate();

    private PluginThemeEvents() {
    }

    public static void onThemeApplied(String themeId, boolean dark, boolean save) {
        if (!save || themeId == null || themeId.isEmpty()) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null || !gate.enter(themeId, dark)) {
            return;
        }
        runtime.publish(new ThemeChangedEvent(themeId, dark, System.currentTimeMillis()));
    }
}
