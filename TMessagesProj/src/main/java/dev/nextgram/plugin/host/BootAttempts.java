package dev.nextgram.plugin.host;

final class BootAttempts {

    static final int SAFE_MODE_THRESHOLD = 2;

    private BootAttempts() {
    }

    static int failuresAfterBoot(boolean interrupted, int previousFailures, boolean externalCodeEnabled) {
        if (!externalCodeEnabled) {
            return 0;
        }
        return interrupted ? Math.max(0, previousFailures) + 1 : 0;
    }

    static boolean shouldEnterSafeMode(int failures) {
        return failures >= SAFE_MODE_THRESHOLD;
    }
}
