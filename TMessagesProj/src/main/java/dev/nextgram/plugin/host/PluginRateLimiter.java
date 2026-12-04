package dev.nextgram.plugin.host;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class PluginRateLimiter {

    public static final class Limit {
        private final int count;
        private final long windowMs;

        public Limit(int count, long windowMs) {
            if (count <= 0 || windowMs <= 0) {
                throw new IllegalArgumentException("Limit and window must be positive");
            }
            this.count = count;
            this.windowMs = windowMs;
        }

        public int count() {
            return count;
        }

        public long windowMs() {
            return windowMs;
        }
    }

    private final Map<String, Deque<Long>> events = new HashMap<>();

    public synchronized boolean tryAcquire(String key, Limit limit, long nowMs) {
        if (key == null || limit == null) {
            return false;
        }
        Deque<Long> timestamps = events.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        long cutoff = nowMs - limit.windowMs();
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.removeFirst();
        }
        if (timestamps.size() >= limit.count()) {
            return false;
        }
        timestamps.addLast(nowMs);
        return true;
    }

    public synchronized int count(String key, Limit limit, long nowMs) {
        Deque<Long> timestamps = events.get(key);
        if (timestamps == null) {
            return 0;
        }
        long cutoff = nowMs - limit.windowMs();
        while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
            timestamps.removeFirst();
        }
        return timestamps.size();
    }

    public synchronized void clear(String key) {
        events.remove(key);
    }

    public synchronized void clear() {
        events.clear();
    }
}
