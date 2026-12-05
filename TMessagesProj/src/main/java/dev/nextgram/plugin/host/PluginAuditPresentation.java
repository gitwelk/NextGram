package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class PluginAuditPresentation {

    public static final int MAX_ROWS = 20;
    private static final int MAX_TOKEN_LENGTH = 48;
    private static final int MAX_DIGITS = 6;

    public static final class Row {

        private final String action;
        private final String result;
        private final int account;
        private final long timestamp;

        private Row(String action, String result, int account, long timestamp) {
            this.action = action;
            this.result = result;
            this.account = account;
            this.timestamp = timestamp;
        }

        public String action() {
            return action;
        }

        public String result() {
            return result;
        }

        public int account() {
            return account;
        }

        public long timestamp() {
            return timestamp;
        }
    }

    private PluginAuditPresentation() {
    }

    public static List<Row> recent(List<PluginAuditLog.Entry> entries) {
        return recent(entries, MAX_ROWS);
    }

    public static List<Row> recent(List<PluginAuditLog.Entry> entries, int limit) {
        if (entries == null || limit <= 0) {
            return Collections.emptyList();
        }
        int bounded = Math.min(limit, MAX_ROWS);
        int start = Math.max(0, entries.size() - bounded);
        List<Row> rows = new ArrayList<>(entries.size() - start);
        for (int index = start; index < entries.size(); index++) {
            PluginAuditLog.Entry entry = entries.get(index);
            rows.add(new Row(
                    safeToken(entry.action(), "event"),
                    safeToken(entry.result(), "done"),
                    entry.account(),
                    entry.timestamp()
            ));
        }
        return Collections.unmodifiableList(rows);
    }

    static String safeToken(String value, String fallback) {
        if (value == null || value.isEmpty() || value.length() > MAX_TOKEN_LENGTH) {
            return fallback;
        }
        int digits = 0;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            boolean allowed = Character.isLetterOrDigit(character)
                    || character == '.'
                    || character == '_'
                    || character == ':'
                    || character == '-';
            if (!allowed) {
                return fallback;
            }
            if (Character.isDigit(character)) {
                digits++;
            }
        }
        return digits > MAX_DIGITS ? fallback : value;
    }
}
