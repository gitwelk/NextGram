package dev.nextgram.plugin.debug;

import android.util.Log;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

import dev.nextgram.plugin.host.PluginRuntime;

public final class BridgeTrace {

    public static final int MAX_ENTRIES = 200;
    private static final String TAG = "ngp-trace";

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>(MAX_ENTRIES);
    private static volatile boolean enabled;

    private BridgeTrace() {
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean setEnabled(boolean value) {
        if (value) {
            PluginRuntime runtime = PluginRuntime.peek();
            if (runtime == null || !runtime.isDeveloperMode()) {
                return false;
            }
        }
        enabled = value;
        return enabled;
    }

    static void setEnabledForTests(boolean value) {
        enabled = value;
    }

    public static void clear() {
        synchronized (ENTRIES) {
            ENTRIES.clear();
        }
    }

    public static List<Entry> snapshot(int limit) {
        return snapshot(null, limit);
    }

    public static List<Entry> snapshot(String pluginId, int limit) {
        if (!enabled) {
            return Collections.emptyList();
        }
        int bounded = Math.max(1, Math.min(MAX_ENTRIES, limit));
        List<Entry> result = new ArrayList<>(bounded);
        synchronized (ENTRIES) {
            Iterator<Entry> iterator = ENTRIES.descendingIterator();
            while (iterator.hasNext() && result.size() < bounded) {
                Entry entry = iterator.next();
                if (pluginId == null || pluginId.equals(entry.pluginId())) {
                    result.add(entry);
                }
            }
        }
        return result;
    }

    public static void record(
            String pluginId,
            String method,
            long startedNanos,
            long finishedNanos,
            int requestBytes,
            int responseBytes,
            String outcome,
            String errorCode
    ) {
        if (!enabled) {
            return;
        }
        long durationMs = Math.max(0L, (finishedNanos - startedNanos) / 1_000_000L);
        String safeMethod = safeMethod(method);
        Entry entry = new Entry(
                System.currentTimeMillis(),
                pluginId,
                safeMethod,
                durationMs,
                requestBytes,
                responseBytes,
                outcome,
                errorCode
        );
        synchronized (ENTRIES) {
            if (ENTRIES.size() >= MAX_ENTRIES) {
                ENTRIES.removeFirst();
            }
            ENTRIES.addLast(entry);
        }
        if (enabled) {
            try {
                Log.d(TAG, "plugin=" + pluginId
                        + " method=" + safeMethod
                        + " durationMs=" + durationMs
                        + " requestBytes=" + requestBytes
                        + " responseBytes=" + responseBytes
                        + " outcome=" + outcome
                        + (errorCode != null ? " code=" + errorCode : ""));
            } catch (RuntimeException ignored) {
            }
        }
    }

    private static String safeMethod(String method) {
        if (method == null) {
            return "";
        }
        int length = Math.min(method.length(), 64);
        StringBuilder safe = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            char character = method.charAt(index);
            boolean allowed = Character.isLetterOrDigit(character)
                    || character == '.'
                    || character == '_'
                    || character == '-';
            safe.append(allowed ? character : '?');
        }
        return safe.toString();
    }

    public static final class Entry {

        private final long at;
        private final String pluginId;
        private final String method;
        private final long durationMs;
        private final int requestBytes;
        private final int responseBytes;
        private final String outcome;
        private final String errorCode;

        private Entry(
                long at,
                String pluginId,
                String method,
                long durationMs,
                int requestBytes,
                int responseBytes,
                String outcome,
                String errorCode
        ) {
            this.at = at;
            this.pluginId = pluginId;
            this.method = method;
            this.durationMs = durationMs;
            this.requestBytes = requestBytes;
            this.responseBytes = responseBytes;
            this.outcome = outcome;
            this.errorCode = errorCode;
        }

        public long at() {
            return at;
        }

        public String pluginId() {
            return pluginId;
        }

        public String method() {
            return method;
        }

        public long durationMs() {
            return durationMs;
        }

        public int requestBytes() {
            return requestBytes;
        }

        public int responseBytes() {
            return responseBytes;
        }

        public String outcome() {
            return outcome;
        }

        public String errorCode() {
            return errorCode;
        }
    }
}
