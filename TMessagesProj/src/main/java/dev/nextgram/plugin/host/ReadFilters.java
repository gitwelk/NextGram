package dev.nextgram.plugin.host;

import java.util.Locale;

public final class ReadFilters {

    private ReadFilters() {
    }

    public static boolean matches(CharSequence text, CharSequence caption, String query) {
        String needle = normalized(query);
        if (needle.isEmpty()) {
            return false;
        }
        return contains(text, needle) || contains(caption, needle);
    }

    private static boolean contains(CharSequence value, String needle) {
        return value != null && value.toString().toLowerCase(Locale.ROOT).contains(needle);
    }

    private static String normalized(String value) {
        return value != null ? value.trim().toLowerCase(Locale.ROOT) : "";
    }
}
