package dev.nextgram.plugin.host;

import java.util.LinkedHashMap;
import java.util.Map;

final class MessageEventGate {

    static final int CAPACITY = 1024;

    private final LinkedHashMap<MessageKey, Boolean> received = bounded();
    private final LinkedHashMap<MessageKey, Boolean> deleted = bounded();
    private final LinkedHashMap<EditKey, Boolean> edited = bounded();

    synchronized boolean allowReceived(int account, long dialogId, int messageId) {
        return allow(received, new MessageKey(account, dialogId, messageId));
    }

    synchronized boolean allowDeleted(int account, long dialogId, int messageId) {
        return allow(deleted, new MessageKey(account, dialogId, messageId));
    }

    synchronized boolean allowEdited(int account, long dialogId, int messageId, long editDate) {
        return allow(edited, new EditKey(account, dialogId, messageId, editDate));
    }

    private static <K> boolean allow(LinkedHashMap<K, Boolean> map, K key) {
        if (map.get(key) != null) {
            return false;
        }
        map.put(key, Boolean.TRUE);
        return true;
    }

    private static <K> LinkedHashMap<K, Boolean> bounded() {
        return new LinkedHashMap<K, Boolean>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, Boolean> eldest) {
                return size() > CAPACITY;
            }
        };
    }

    private static final class MessageKey {

        private final int account;
        private final long dialogId;
        private final int messageId;

        private MessageKey(int account, long dialogId, int messageId) {
            this.account = account;
            this.dialogId = dialogId;
            this.messageId = messageId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof MessageKey)) {
                return false;
            }
            MessageKey key = (MessageKey) other;
            return account == key.account && dialogId == key.dialogId && messageId == key.messageId;
        }

        @Override
        public int hashCode() {
            int result = account;
            result = 31 * result + (int) (dialogId ^ (dialogId >>> 32));
            result = 31 * result + messageId;
            return result;
        }
    }

    private static final class EditKey {

        private final int account;
        private final long dialogId;
        private final int messageId;
        private final long editDate;

        private EditKey(int account, long dialogId, int messageId, long editDate) {
            this.account = account;
            this.dialogId = dialogId;
            this.messageId = messageId;
            this.editDate = editDate;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof EditKey)) {
                return false;
            }
            EditKey key = (EditKey) other;
            return account == key.account
                    && dialogId == key.dialogId
                    && messageId == key.messageId
                    && editDate == key.editDate;
        }

        @Override
        public int hashCode() {
            int result = account;
            result = 31 * result + (int) (dialogId ^ (dialogId >>> 32));
            result = 31 * result + messageId;
            result = 31 * result + (int) (editDate ^ (editDate >>> 32));
            return result;
        }
    }
}
