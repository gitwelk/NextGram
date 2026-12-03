package dev.nextgram.plugin.theme;

import java.util.Locale;

import dev.nextgram.plugin.host.PluginFormatException;

public final class ThemeColorUtil {

    private ThemeColorUtil() {
    }

    public static int parse(String value) throws PluginFormatException {
        if (value == null || (value.length() != 7 && value.length() != 9) || value.charAt(0) != '#') {
            throw new PluginFormatException("E_FORMAT", "Invalid color: " + value);
        }
        long parsed = 0;
        for (int i = 1; i < value.length(); i++) {
            int digit = Character.digit(value.charAt(i), 16);
            if (digit < 0) {
                throw new PluginFormatException("E_FORMAT", "Invalid color: " + value);
            }
            parsed = (parsed << 4) | digit;
        }
        if (value.length() == 7) {
            return 0xFF000000 | (int) parsed;
        }
        return (int) parsed;
    }

    public static String normalize(String value) throws PluginFormatException {
        return toHex(parse(value));
    }

    public static String toHex(int color) {
        return String.format(Locale.US, "#%08X", color);
    }

    public static int alpha(int color) {
        return (color >>> 24) & 0xFF;
    }

    public static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    public static int blend(int base, int overlay, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        int baseAlpha = alpha(base);
        int overlayAlpha = alpha(overlay);
        int r = channel(base, 16, overlay, clamped);
        int g = channel(base, 8, overlay, clamped);
        int b = channel(base, 0, overlay, clamped);
        int a = (int) Math.round(baseAlpha + (overlayAlpha - baseAlpha) * clamped);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int channel(int base, int shift, int overlay, double ratio) {
        int baseChannel = (base >> shift) & 0xFF;
        int overlayChannel = (overlay >> shift) & 0xFF;
        return (int) Math.round(baseChannel + (overlayChannel - baseChannel) * ratio);
    }

    public static int darken(int color, double ratio) {
        return blend(color, 0xFF000000, ratio);
    }

    public static int lighten(int color, double ratio) {
        return blend(color, 0xFFFFFFFF, ratio);
    }

    public static double luminance(int color) {
        int opaque = color | 0xFF000000;
        double r = linear((opaque >> 16) & 0xFF);
        double g = linear((opaque >> 8) & 0xFF);
        double b = linear(opaque & 0xFF);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return value <= 0.03928 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    public static double contrast(int first, int second) {
        double left = luminance(first);
        double right = luminance(second);
        double lighter = Math.max(left, right);
        double darker = Math.min(left, right);
        return (lighter + 0.05) / (darker + 0.05);
    }

    public static int textColorFor(int background) {
        return contrast(0xFF000000, background) >= contrast(0xFFFFFFFF, background)
                ? 0xFF000000
                : 0xFFFFFFFF;
    }
}
