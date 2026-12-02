package dev.nextgram.plugin.ui;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

public final class PluginFormat {

    private PluginFormat() {
    }

    public static String size(long bytes) {
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024f);
        }
        return bytes + " B";
    }

    public static String shortHash(String hash) {
        if (hash == null || hash.isEmpty()) {
            return "";
        }
        if (hash.length() <= 16) {
            return hash;
        }
        return hash.substring(0, 16) + "…";
    }

    public static String date(long timestamp) {
        if (timestamp <= 0) {
            return "";
        }
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(timestamp));
    }
}
