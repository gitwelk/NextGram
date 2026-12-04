package dev.nextgram.plugin.automation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.host.PluginRateLimiter;
import dev.nextgram.plugin.v1.capabilities.RuleLimits;

public final class AutomationLimits {

    public static final int SENDS_PER_MINUTE = 20;
    public static final int SENDS_PER_DAY = 500;
    public static final int DELETES_PER_MINUTE = 60;
    public static final int DELETES_PER_DAY = 2000;

    private static final long MINUTE_MS = 60_000L;
    private static final long DAY_MS = 86_400_000L;

    private final PluginRateLimiter limiter;
    private final Map<String, Long> floodWaits = new HashMap<>();
    private final Map<String, Set<String>> keys = new HashMap<>();

    public AutomationLimits() {
        this(new PluginRateLimiter());
    }

    public AutomationLimits(PluginRateLimiter limiter) {
        this.limiter = limiter;
    }

    public synchronized boolean allowSend(
            String pluginId,
            int account,
            RuleLimits ruleLimits,
            long now
    ) {
        return allow(
                pluginId,
                account,
                ruleLimits,
                now,
                "send",
                SENDS_PER_MINUTE,
                SENDS_PER_DAY
        );
    }

    public synchronized boolean allowDelete(
            String pluginId,
            int account,
            RuleLimits ruleLimits,
            long now
    ) {
        return allow(
                pluginId,
                account,
                ruleLimits,
                now,
                "delete",
                DELETES_PER_MINUTE,
                DELETES_PER_DAY
        );
    }

    private boolean allow(
            String pluginId,
            int account,
            RuleLimits ruleLimits,
            long now,
            String operation,
            int globalMinute,
            int globalDay
    ) {
        if (pluginId == null || account < 0 || isFloodWaiting(pluginId, now)) {
            return false;
        }
        int ruleMinute = ruleLimits != null ? ruleLimits.maxRunsPerMinute() : 0;
        int ruleDay = ruleLimits != null ? ruleLimits.maxRunsPerDay() : 0;
        PluginRateLimiter.Limit minute = new PluginRateLimiter.Limit(
                effective(globalMinute, ruleMinute),
                MINUTE_MS
        );
        PluginRateLimiter.Limit day = new PluginRateLimiter.Limit(
                effective(globalDay, ruleDay),
                DAY_MS
        );
        String base = pluginId + ':' + operation + ':' + account;
        String minuteKey = base + ":minute";
        String dayKey = base + ":day";
        if (limiter.count(minuteKey, minute, now) >= minute.count()
                || limiter.count(dayKey, day, now) >= day.count()) {
            return false;
        }
        if (!limiter.tryAcquire(minuteKey, minute, now) || !limiter.tryAcquire(dayKey, day, now)) {
            return false;
        }
        remember(pluginId, minuteKey);
        remember(pluginId, dayKey);
        return true;
    }

    private static int effective(int global, int rule) {
        return rule > 0 && rule < global ? rule : global;
    }

    public synchronized void noteFloodWait(String pluginId, long untilMs) {
        if (pluginId == null || untilMs <= 0) {
            return;
        }
        Long current = floodWaits.get(pluginId);
        if (current == null || untilMs > current) {
            floodWaits.put(pluginId, untilMs);
        }
    }

    public synchronized boolean isFloodWaiting(String pluginId, long now) {
        Long until = floodWaits.get(pluginId);
        return until != null && now < until;
    }

    public synchronized void clear(String pluginId) {
        if (pluginId == null) {
            return;
        }
        floodWaits.remove(pluginId);
        Set<String> pluginKeys = keys.remove(pluginId);
        if (pluginKeys != null) {
            for (String key : pluginKeys) {
                limiter.clear(key);
            }
        }
    }

    private void remember(String pluginId, String key) {
        keys.computeIfAbsent(pluginId, ignored -> new HashSet<>()).add(key);
    }
}
