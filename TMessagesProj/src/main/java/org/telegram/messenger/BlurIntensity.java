package org.telegram.messenger;

public final class BlurIntensity {

    public static final int DEFAULT_STRENGTH = 50;
    public static final int MIN_STRENGTH = 1;
    public static final int MAX_STRENGTH = 100;

    private static volatile int strength = DEFAULT_STRENGTH;
    private static volatile String owner;

    public static float scale() {
        return strength / (float) DEFAULT_STRENGTH;
    }

    public static int strength() {
        return strength;
    }

    public static void setStrength(String pluginId, int value) {
        owner = pluginId;
        strength = clamp(value);
    }

    public static void reset(String pluginId) {
        if (pluginId != null && pluginId.equals(owner)) {
            owner = null;
            strength = DEFAULT_STRENGTH;
        }
    }

    public static void resetAll() {
        owner = null;
        strength = DEFAULT_STRENGTH;
    }

    private static int clamp(int value) {
        return Math.max(MIN_STRENGTH, Math.min(MAX_STRENGTH, value));
    }

    private BlurIntensity() {
    }
}
