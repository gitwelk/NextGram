package dev.nextgram.plugin.automation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.host.PluginAuditLog;

public final class AutomationAudit {

    public static final int MAX_ENTRIES = 100;
    public static final String RUN = "run";
    public static final String SKIP = "skip";
    public static final String ERROR = "error";
    public static final String FLOOD_WAIT = "flood_wait";

    private final PluginAuditLog log;
    private final Map<String, Deque<Entry>> entries = new LinkedHashMap<>();

    public AutomationAudit() {
        this(new PluginAuditLog());
    }

    public AutomationAudit(PluginAuditLog log) {
        this.log = log;
    }

    public void run(String pluginId, String ruleId, int actionCount, long timestamp) {
        record(pluginId, RUN, ruleId, actionCount, "", timestamp);
    }

    public void skip(String pluginId, String ruleId, long timestamp) {
        record(pluginId, SKIP, ruleId, 0, "", timestamp);
    }

    public void error(
            String pluginId,
            String ruleId,
            int actionCount,
            String errorCode,
            long timestamp
    ) {
        record(pluginId, ERROR, ruleId, actionCount, errorCode, timestamp);
    }

    public void floodWait(String pluginId, String ruleId, long timestamp) {
        record(pluginId, FLOOD_WAIT, ruleId, 0, "", timestamp);
    }

    public synchronized void record(
            String pluginId,
            String kind,
            String ruleId,
            int actionCount,
            String errorCode,
            long timestamp
    ) {
        if (pluginId == null || kind == null) {
            return;
        }
        String safeRuleId = ruleId != null ? ruleId : "";
        String safeError = errorCode != null ? errorCode : "";
        Deque<Entry> pluginEntries = entries.computeIfAbsent(pluginId, ignored -> new ArrayDeque<>());
        pluginEntries.addLast(new Entry(safeRuleId, kind, actionCount, safeError, timestamp));
        while (pluginEntries.size() > MAX_ENTRIES) {
            pluginEntries.removeFirst();
        }
        log.record(
                pluginId,
                "automation." + kind,
                -1,
                0,
                0,
                new int[0],
                summary(safeRuleId, actionCount, safeError),
                timestamp
        );
    }

    public synchronized List<Entry> entries(String pluginId) {
        Deque<Entry> pluginEntries = entries.get(pluginId);
        return pluginEntries == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(pluginEntries));
    }

    private static String summary(String ruleId, int actionCount, String errorCode) {
        String summary = "rule=" + ruleId + " actions=" + actionCount;
        return errorCode.isEmpty() ? summary : summary + " error=" + errorCode;
    }

    public static final class Entry {

        private final String ruleId;
        private final String kind;
        private final int actionCount;
        private final String errorCode;
        private final long timestamp;

        private Entry(
                String ruleId,
                String kind,
                int actionCount,
                String errorCode,
                long timestamp
        ) {
            this.ruleId = ruleId;
            this.kind = kind;
            this.actionCount = actionCount;
            this.errorCode = errorCode;
            this.timestamp = timestamp;
        }

        public String ruleId() {
            return ruleId;
        }

        public String kind() {
            return kind;
        }

        public int actionCount() {
            return actionCount;
        }

        public String errorCode() {
            return errorCode;
        }

        public long timestamp() {
            return timestamp;
        }
    }
}
