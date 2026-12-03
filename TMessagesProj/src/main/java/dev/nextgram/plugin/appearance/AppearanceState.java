package dev.nextgram.plugin.appearance;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AppearanceState {

    private String activePluginId;
    private String previousThemeKey;
    private String baseThemeKey;
    private final Map<String, Map<String, Integer>> customColors = new LinkedHashMap<>();

    public AppearanceState() {
    }

    public AppearanceState(String activePluginId, String previousThemeKey, String baseThemeKey) {
        this.activePluginId = activePluginId;
        this.previousThemeKey = previousThemeKey;
        this.baseThemeKey = baseThemeKey;
    }

    public synchronized String activePluginId() {
        return activePluginId;
    }

    public synchronized String previousThemeKey() {
        return previousThemeKey;
    }

    public synchronized String baseThemeKey() {
        return baseThemeKey;
    }

    public synchronized boolean hasActive() {
        return activePluginId != null;
    }

    public synchronized boolean isActive(String pluginId) {
        return pluginId != null && pluginId.equals(activePluginId);
    }

    public synchronized String activate(
            String pluginId,
            String currentThemeKey,
            Map<String, Integer> colors
    ) {
        if (pluginId == null || pluginId.isEmpty()) {
            throw new IllegalArgumentException("Plugin id is required");
        }
        String previousActive = activePluginId;
        if (previousActive == null) {
            previousThemeKey = currentThemeKey;
            baseThemeKey = currentThemeKey;
        } else if (!previousActive.equals(pluginId)) {
            previousThemeKey = currentThemeKey;
        }
        activePluginId = pluginId;
        customColors.put(pluginId, copy(colors));
        return previousActive;
    }

    public synchronized String deactivate() {
        if (activePluginId == null) {
            return null;
        }
        String restoreKey = previousThemeKey != null ? previousThemeKey : baseThemeKey;
        customColors.remove(activePluginId);
        activePluginId = null;
        previousThemeKey = null;
        baseThemeKey = null;
        return restoreKey;
    }

    public synchronized String deactivateIfActive(String pluginId) {
        if (!isActive(pluginId)) {
            return null;
        }
        return deactivate();
    }

    public synchronized String safeMode() {
        String restoreKey = deactivate();
        customColors.clear();
        return restoreKey;
    }

    public synchronized String boot(boolean activeUsable) {
        return boot(activeUsable, true);
    }

    public synchronized String boot(boolean activeUsable, boolean themeCurrent) {
        if (activePluginId != null && (!activeUsable || !themeCurrent)) {
            return deactivate();
        }
        return null;
    }

    public synchronized void setCustomColors(String pluginId, Map<String, Integer> colors) {
        if (pluginId == null || pluginId.isEmpty()) {
            return;
        }
        customColors.put(pluginId, copy(colors));
    }

    public synchronized Map<String, Integer> customColors(String pluginId) {
        Map<String, Integer> colors = customColors.get(pluginId);
        return colors != null ? colors : Collections.emptyMap();
    }

    public synchronized int customColor(String pluginId, String key, int fallback) {
        if (!isActive(pluginId) || key == null) {
            return fallback;
        }
        Map<String, Integer> colors = customColors.get(pluginId);
        if (colors == null) {
            return fallback;
        }
        Integer color = colors.get(key);
        return color != null ? color : fallback;
    }

    public synchronized void clearCustomColors(String pluginId) {
        customColors.remove(pluginId);
    }

    public synchronized void clear() {
        activePluginId = null;
        previousThemeKey = null;
        baseThemeKey = null;
        customColors.clear();
    }

    private static Map<String, Integer> copy(Map<String, Integer> source) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
