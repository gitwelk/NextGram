package dev.nextgram.plugin.theme;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MappedTheme {

    private final Map<String, String> colors;
    private final List<String> warnings;

    private MappedTheme(Map<String, String> colors, List<String> warnings) {
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));
        this.warnings = Collections.unmodifiableList(warnings);
    }

    public static MappedTheme of(Map<String, String> colors, List<String> warnings) {
        return new MappedTheme(colors, warnings);
    }

    public Map<String, String> colors() {
        return colors;
    }

    public String color(String key) {
        return colors.get(key);
    }

    public int colorInt(String key) {
        String value = colors.get(key);
        if (value == null) {
            return 0;
        }
        try {
            return ThemeColorUtil.parse(value);
        } catch (Exception ignored) {
            return 0;
        }
    }

    public List<String> warnings() {
        return warnings;
    }

    public String toAtTheme() {
        StringBuilder builder = new StringBuilder(colors.size() * 32);
        for (Map.Entry<String, String> entry : colors.entrySet()) {
            builder.append(entry.getKey()).append('=').append(entry.getValue()).append('\n');
        }
        return builder.toString();
    }
}
