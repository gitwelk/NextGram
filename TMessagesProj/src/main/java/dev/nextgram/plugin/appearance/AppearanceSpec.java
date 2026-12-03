package dev.nextgram.plugin.appearance;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.host.AppearanceTheme;

public final class AppearanceSpec {

    private final AppearanceTheme.Base base;
    private final Map<String, Integer> colors;
    private final Map<String, Integer> rawColors;
    private final Map<String, Integer> customColors;

    private AppearanceSpec(
            AppearanceTheme.Base base,
            Map<String, Integer> colors,
            Map<String, Integer> rawColors,
            Map<String, Integer> customColors
    ) {
        this.base = base;
        this.colors = copy(colors);
        this.rawColors = copy(rawColors);
        this.customColors = copy(customColors);
    }

    public static AppearanceSpec from(AppearanceTheme theme) {
        if (theme == null) {
            throw new IllegalArgumentException("Theme is required");
        }
        return new AppearanceSpec(
                theme.base() != null ? theme.base() : AppearanceTheme.Base.LIGHT,
                theme.colors(),
                theme.rawColors(),
                theme.customColors()
        );
    }

    public AppearanceTheme.Base base() {
        return base;
    }

    public Map<String, Integer> colors() {
        return colors;
    }

    public Map<String, Integer> rawColors() {
        return rawColors;
    }

    public Map<String, Integer> customColors() {
        return customColors;
    }

    private static Map<String, Integer> copy(Map<String, Integer> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
