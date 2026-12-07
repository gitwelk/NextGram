/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class AppearanceTheme {

    public enum Base {
        LIGHT,
        DARK,
        AMOLED
    }

    private static final int MAX_ENTRIES = 256;
    private static final int MAX_KEY_LENGTH = 128;
    private static final Pattern RAW_KEY = Pattern.compile("[A-Za-z0-9_]+");
    private static final Pattern CUSTOM_KEY = Pattern.compile("[a-zA-Z0-9._-]{1,128}");

    private final Base base;
    private final Map<String, Integer> colors;
    private final Map<String, Integer> rawColors;
    private final Map<String, Integer> customColors;

    private AppearanceTheme(
            Base base,
            Map<String, Integer> colors,
            Map<String, Integer> rawColors,
            Map<String, Integer> customColors
    ) {
        this.base = base;
        this.colors = immutableCopy(colors);
        this.rawColors = immutableCopy(rawColors);
        this.customColors = immutableCopy(customColors);
    }

    public Base base() {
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

    public static Builder builder(Base base) {
        return new Builder(base == null ? Base.LIGHT : base);
    }

    private static Map<String, Integer> immutableCopy(Map<String, Integer> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    public static final class Builder {

        private final Base base;
        private final Map<String, Integer> colors = new LinkedHashMap<>();
        private final Map<String, Integer> rawColors = new LinkedHashMap<>();
        private final Map<String, Integer> customColors = new LinkedHashMap<>();

        private Builder(Base base) {
            this.base = base;
        }

        public Builder color(String token, int color) {
            requireKey(token);
            if (!AppearancePalette.isKnown(token)) {
                throw new IllegalArgumentException("Unknown palette token: " + token);
            }
            put(colors, token, color);
            return this;
        }

        public Builder rawColor(String upstreamKey, int color) {
            requireKey(upstreamKey);
            if (!RAW_KEY.matcher(upstreamKey).matches()) {
                throw new IllegalArgumentException("Invalid raw color key: " + upstreamKey);
            }
            put(rawColors, upstreamKey, color);
            return this;
        }

        public Builder customColor(String key, int color) {
            requireKey(key);
            if (!CUSTOM_KEY.matcher(key).matches()) {
                throw new IllegalArgumentException("Invalid custom color key: " + key);
            }
            put(customColors, key, color);
            return this;
        }

        public AppearanceTheme build() {
            return new AppearanceTheme(base, colors, rawColors, customColors);
        }

        private static void requireKey(String key) {
            if (key == null || key.isEmpty()) {
                throw new IllegalArgumentException("Color key is required");
            }
            if (key.length() > MAX_KEY_LENGTH) {
                throw new IllegalArgumentException("Color key is longer than " + MAX_KEY_LENGTH + " characters");
            }
        }

        private static void put(Map<String, Integer> target, String key, int color) {
            if (!target.containsKey(key) && target.size() >= MAX_ENTRIES) {
                throw new IllegalArgumentException("Color map is limited to " + MAX_ENTRIES + " entries");
            }
            target.put(key, color);
        }
    }
}
