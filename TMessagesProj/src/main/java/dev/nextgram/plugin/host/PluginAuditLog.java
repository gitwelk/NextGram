package dev.nextgram.plugin.host;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PluginAuditLog {

    public static final int MAX_ENTRIES_PER_PLUGIN = 100;

    public static final class Entry {
        private final String action;
        private final int account;
        private final long dialogId;
        private final long targetId;
        private final int[] messageIds;
        private final String result;
        private final long timestamp;

        Entry(
                String action,
                int account,
                long dialogId,
                long targetId,
                int[] messageIds,
                String result,
                long timestamp
        ) {
            this.action = action;
            this.account = account;
            this.dialogId = dialogId;
            this.targetId = targetId;
            this.messageIds = messageIds != null ? messageIds.clone() : new int[0];
            this.result = result;
            this.timestamp = timestamp;
        }

        public String action() {
            return action;
        }

        public int account() {
            return account;
        }

        public long dialogId() {
            return dialogId;
        }

        public long targetId() {
            return targetId;
        }

        public int[] messageIds() {
            return messageIds.clone();
        }

        public String result() {
            return result;
        }

        public long timestamp() {
            return timestamp;
        }
    }

    private final Map<String, Deque<Entry>> entries = new LinkedHashMap<>();

    public synchronized void record(
            String pluginId,
            String action,
            int account,
            long dialogId,
            long targetId,
            int[] messageIds,
            String result,
            long timestamp
    ) {
        if (pluginId == null || action == null) {
            return;
        }
        Deque<Entry> pluginEntries = entries.computeIfAbsent(pluginId, ignored -> new ArrayDeque<>());
        pluginEntries.addLast(new Entry(action, account, dialogId, targetId, messageIds, result, timestamp));
        while (pluginEntries.size() > MAX_ENTRIES_PER_PLUGIN) {
            pluginEntries.removeFirst();
        }
    }

    public synchronized List<Entry> entries(String pluginId) {
        Deque<Entry> pluginEntries = entries.get(pluginId);
        return pluginEntries == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(pluginEntries));
    }

    public synchronized void clear(String pluginId) {
        entries.remove(pluginId);
    }
}
