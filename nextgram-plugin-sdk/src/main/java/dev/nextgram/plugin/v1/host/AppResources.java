/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.host;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AppResources {

    private final Map<FontRole, String> fonts;
    private final float fontScale;
    private final Map<SoundRole, String> sounds;
    private final WallpaperSpec wallpaper;
    private final Map<String, String> icons;
    private final Map<String, String> strings;
    private final Map<HapticRole, int[]> haptics;
    private final Map<MotionRole, Motion> motions;
    private final boolean hasChrome;
    private final int statusBarColor;
    private final int navigationBarColor;
    private final boolean lightIcons;

    private AppResources(Builder builder) {
        this.fonts = immutableCopy(builder.fonts);
        this.fontScale = builder.fontScale;
        this.sounds = immutableCopy(builder.sounds);
        this.wallpaper = builder.wallpaper;
        this.icons = immutableCopy(builder.icons);
        this.strings = immutableCopy(builder.strings);
        this.haptics = immutableHaptics(builder.haptics);
        this.motions = Collections.unmodifiableMap(new LinkedHashMap<>(builder.motions));
        this.hasChrome = builder.hasChrome;
        this.statusBarColor = builder.statusBarColor;
        this.navigationBarColor = builder.navigationBarColor;
        this.lightIcons = builder.lightIcons;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Map<FontRole, String> fonts() {
        return fonts;
    }

    public float fontScale() {
        return fontScale;
    }

    public Map<SoundRole, String> sounds() {
        return sounds;
    }

    public WallpaperSpec wallpaper() {
        return wallpaper;
    }

    public Map<String, String> icons() {
        return icons;
    }

    public Map<String, String> strings() {
        return strings;
    }

    public Map<HapticRole, int[]> haptics() {
        Map<HapticRole, int[]> copy = new LinkedHashMap<>();
        for (Map.Entry<HapticRole, int[]> entry : haptics.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().clone());
        }
        return Collections.unmodifiableMap(copy);
    }

    public int[] haptic(HapticRole role) {
        int[] pattern = haptics.get(role);
        return pattern != null ? pattern.clone() : new int[0];
    }

    public Map<MotionRole, Motion> motions() {
        return motions;
    }

    public Motion motion(MotionRole role) {
        return motions.get(role);
    }

    public boolean hasChrome() {
        return hasChrome;
    }

    public int statusBarColor() {
        return statusBarColor;
    }

    public int navigationBarColor() {
        return navigationBarColor;
    }

    public boolean lightIcons() {
        return lightIcons;
    }

    private static <K> Map<K, String> immutableCopy(Map<K, String> source) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    private static Map<HapticRole, int[]> immutableHaptics(Map<HapticRole, int[]> source) {
        Map<HapticRole, int[]> copy = new LinkedHashMap<>();
        for (Map.Entry<HapticRole, int[]> entry : source.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().clone());
        }
        return Collections.unmodifiableMap(copy);
    }

    public static final class Motion {

        private final int durationMs;
        private final float easing;

        private Motion(int durationMs, float easing) {
            this.durationMs = durationMs;
            this.easing = easing;
        }

        public int durationMs() {
            return durationMs;
        }

        public float easing() {
            return easing;
        }
    }

    public static final class Builder {

        private final Map<FontRole, String> fonts = new LinkedHashMap<>();
        private float fontScale;
        private final Map<SoundRole, String> sounds = new LinkedHashMap<>();
        private WallpaperSpec wallpaper;
        private final Map<String, String> icons = new LinkedHashMap<>();
        private final Map<String, String> strings = new LinkedHashMap<>();
        private final Map<HapticRole, int[]> haptics = new LinkedHashMap<>();
        private final Map<MotionRole, Motion> motions = new LinkedHashMap<>();
        private boolean hasChrome;
        private int statusBarColor;
        private int navigationBarColor;
        private boolean lightIcons;

        private Builder() {
        }

        public Builder font(FontRole role, String assetPath) {
            requireRole(role, "Font role");
            fonts.put(role, assetPath != null ? assetPath : "");
            return this;
        }

        public Builder fontScale(float scale) {
            this.fontScale = scale;
            return this;
        }

        public Builder sound(SoundRole role, String assetPath) {
            requireRole(role, "Sound role");
            sounds.put(role, assetPath != null ? assetPath : "");
            return this;
        }

        public Builder wallpaper(WallpaperSpec wallpaper) {
            this.wallpaper = wallpaper;
            return this;
        }

        public Builder icon(String iconKey, String assetPath) {
            icons.put(requireKey(iconKey, "Icon key"), assetPath != null ? assetPath : "");
            return this;
        }

        public Builder string(String key, String value) {
            strings.put(requireKey(key, "String key"), value != null ? value : "");
            return this;
        }

        public Builder haptic(HapticRole role, int[] pattern) {
            requireRole(role, "Haptic role");
            haptics.put(role, pattern != null ? pattern.clone() : new int[0]);
            return this;
        }

        public Builder motion(MotionRole role, int durationMs, float easing) {
            requireRole(role, "Motion role");
            motions.put(role, new Motion(durationMs, easing));
            return this;
        }

        public Builder chrome(int statusBarColor, int navigationBarColor, boolean lightIcons) {
            this.hasChrome = true;
            this.statusBarColor = statusBarColor;
            this.navigationBarColor = navigationBarColor;
            this.lightIcons = lightIcons;
            return this;
        }

        public AppResources build() {
            return new AppResources(this);
        }

        private static void requireRole(Enum<?> role, String message) {
            if (role == null) {
                throw new IllegalArgumentException(message + " is required");
            }
        }

        private static String requireKey(String key, String message) {
            if (key == null || key.isEmpty()) {
                throw new IllegalArgumentException(message + " is required");
            }
            return key;
        }
    }
}
