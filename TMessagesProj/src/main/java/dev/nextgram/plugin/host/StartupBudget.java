package dev.nextgram.plugin.host;

final class StartupBudget {

    static final long TOTAL_LOAD_BUDGET_MS = 1500;
    static final int REFERENCE_PLUGIN_COUNT = 50;
    static final long REFERENCE_PER_PLUGIN_MS = TOTAL_LOAD_BUDGET_MS / REFERENCE_PLUGIN_COUNT;

    private StartupBudget() {
    }

    static boolean isExceeded(long startMs, long nowMs) {
        return nowMs - startMs > TOTAL_LOAD_BUDGET_MS;
    }
}
