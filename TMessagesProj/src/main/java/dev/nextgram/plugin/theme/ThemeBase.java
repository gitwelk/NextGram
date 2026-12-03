package dev.nextgram.plugin.theme;

import java.util.Locale;

public enum ThemeBase {
    LIGHT("light"),
    DARK("dark"),
    AMOLED("amoled");

    private final String value;

    ThemeBase(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static ThemeBase fromValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.toLowerCase(Locale.US);
        for (ThemeBase base : values()) {
            if (base.value.equals(normalized)) {
                return base;
            }
        }
        return null;
    }
}
