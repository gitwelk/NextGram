package dev.nextgram.plugin.host;

public final class ReadLimits {

    public static final int MESSAGES_MAX = 100;
    public static final int SEARCH_MAX = 50;
    public static final int DIALOGS_MAX = 100;
    public static final int MESSAGES_DEFAULT = 50;
    public static final int SEARCH_DEFAULT = 50;
    public static final int DIALOGS_DEFAULT = 100;

    private ReadLimits() {
    }

    public static int messages(int limit) {
        return clamp(limit, MESSAGES_DEFAULT, MESSAGES_MAX);
    }

    public static int search(int limit) {
        return clamp(limit, SEARCH_DEFAULT, SEARCH_MAX);
    }

    public static int dialogs(int limit) {
        return clamp(limit, DIALOGS_DEFAULT, DIALOGS_MAX);
    }

    public static int offset(int offset) {
        return Math.max(0, offset);
    }

    private static int clamp(int limit, int fallback, int max) {
        if (limit < 0) {
            return fallback;
        }
        return Math.min(limit, max);
    }
}
