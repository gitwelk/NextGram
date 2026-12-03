package dev.nextgram.plugin.theme;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PluginTheme {

    private final String id;
    private final String name;
    private final ThemeBase base;
    private final Map<String, String> colors;
    private final Wallpaper wallpaper;
    private final Map<String, String> fonts;
    private final Map<String, String> icons;
    private final String sourcePath;
    private final List<String> warnings;

    public static PluginTheme of(String id, String name, ThemeBase base, Map<String, String> colors) {
        return new PluginTheme(id, name, base, colors, null,
                Collections.emptyMap(), Collections.emptyMap(), "", Collections.emptyList());
    }

    PluginTheme(String id, String name, ThemeBase base, Map<String, String> colors,
                Wallpaper wallpaper, Map<String, String> fonts, Map<String, String> icons,
                String sourcePath, List<String> warnings) {
        this.id = id;
        this.name = name;
        this.base = base;
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
        this.wallpaper = wallpaper;
        this.fonts = Collections.unmodifiableMap(new LinkedHashMap<>(fonts));
        this.icons = Collections.unmodifiableMap(new LinkedHashMap<>(icons));
        this.sourcePath = sourcePath;
        this.warnings = Collections.unmodifiableList(warnings);
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public ThemeBase base() {
        return base;
    }

    public Map<String, String> colors() {
        return colors;
    }

    public String color(String token) {
        return colors.get(token);
    }

    public Wallpaper wallpaper() {
        return wallpaper;
    }

    public Map<String, String> fonts() {
        return fonts;
    }

    public Map<String, String> icons() {
        return icons;
    }

    public String sourcePath() {
        return sourcePath;
    }

    public List<String> warnings() {
        return warnings;
    }

    public Set<String> assetPaths() {
        Set<String> result = new LinkedHashSet<>();
        if (wallpaper != null && wallpaper.asset() != null) {
            result.add(wallpaper.asset());
        }
        result.addAll(fonts.values());
        result.addAll(icons.values());
        return result;
    }

    public static final class Wallpaper {
        private final String asset;
        private final String mode;
        private final float dim;

        Wallpaper(String asset, String mode, float dim) {
            this.asset = asset;
            this.mode = mode;
            this.dim = dim;
        }

        public String asset() {
            return asset;
        }

        public String mode() {
            return mode;
        }

        public float dim() {
            return dim;
        }
    }
}
