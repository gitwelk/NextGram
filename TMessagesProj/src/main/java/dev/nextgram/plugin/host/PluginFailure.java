package dev.nextgram.plugin.host;

import java.util.Locale;

public final class PluginFailure {

    public enum Kind {
        FATAL,
        ORDINARY
    }

    public static final int ORDINARY_LIMIT = 3;

    private static final String[] ENGINE_VIOLATIONS = {
            "out of memory",
            "stack overflow",
            "maximum call stack"
    };

    private PluginFailure() {
    }

    public static Kind classify(Throwable error) {
        if (error == null) {
            return Kind.ORDINARY;
        }
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof PluginFatalException
                    || current instanceof StackOverflowError
                    || current instanceof SecurityException) {
                return Kind.FATAL;
            }
            if (isEngineViolation(current.getMessage())) {
                return Kind.FATAL;
            }
            if (current.getCause() == current) {
                break;
            }
        }
        return Kind.ORDINARY;
    }

    public static boolean disables(Kind kind, int failures) {
        return kind == Kind.FATAL || failures >= ORDINARY_LIMIT;
    }

    static boolean isEngineViolation(String message) {
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase(Locale.ROOT);
        for (String marker : ENGINE_VIOLATIONS) {
            if (normalized.contains(marker)) {
                return true;
            }
        }
        return false;
    }
}
