package dev.nextgram.plugin.host;

import java.util.LinkedHashMap;
import java.util.Map;

final class PluginUpdateGate {

    static final int CAPACITY = 1024;
    static final long REACTION_WINDOW_MS = 2500L;

    private final LinkedHashMap<Key, Boolean> pinned = bounded();
    private final LinkedHashMap<Key, Boolean> read = bounded();
    private final LinkedHashMap<Key, Long> reactions = boundedExpiring();
    private final LinkedHashMap<MemberKey, Boolean> members = boundedMembers();
    private final LinkedHashMap<MemberKey, Boolean> admins = boundedMembers();

    synchronized boolean allowPinned(
            int account, long dialogId, int messageId, boolean pinned, int pts) {
        return allow(this.pinned, new Key(account, dialogId, messageId, pts, pinned ? 1 : 0));
    }

    synchronized boolean allowRead(int account, long dialogId, int pts, int fingerprint) {
        return allow(read, new Key(account, dialogId, fingerprint, pts, 0));
    }

    synchronized boolean allowReaction(
            int account, long dialogId, int messageId, int fingerprint, long now) {
        Key key = new Key(account, dialogId, messageId, fingerprint, 0);
        Long seenAt = reactions.get(key);
        if (seenAt != null && now - seenAt < REACTION_WINDOW_MS) {
            return false;
        }
        reactions.put(key, now);
        return true;
    }

    synchronized boolean allowMember(
            int account, long dialogId, long userId, int change, int version) {
        return allowMember(members, new MemberKey(account, dialogId, userId, change, version));
    }

    synchronized boolean allowAdmin(
            int account, long dialogId, long userId, int version, int fingerprint) {
        return allowMember(admins, new MemberKey(account, dialogId, userId, fingerprint, version));
    }

    private static boolean allowMember(LinkedHashMap<MemberKey, Boolean> map, MemberKey key) {
        if (map.get(key) != null) {
            return false;
        }
        map.put(key, Boolean.TRUE);
        return true;
    }

    private static boolean allow(LinkedHashMap<Key, Boolean> map, Key key) {
        if (map.get(key) != null) {
            return false;
        }
        map.put(key, Boolean.TRUE);
        return true;
    }

    private static LinkedHashMap<Key, Boolean> bounded() {
        return new LinkedHashMap<Key, Boolean>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Key, Boolean> eldest) {
                return size() > CAPACITY;
            }
        };
    }

    private static LinkedHashMap<Key, Long> boundedExpiring() {
        return new LinkedHashMap<Key, Long>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Key, Long> eldest) {
                return size() > CAPACITY;
            }
        };
    }

    private static LinkedHashMap<MemberKey, Boolean> boundedMembers() {
        return new LinkedHashMap<MemberKey, Boolean>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<MemberKey, Boolean> eldest) {
                return size() > CAPACITY;
            }
        };
    }

    private static final class MemberKey {

        private final int account;
        private final long dialogId;
        private final long userId;
        private final int fingerprint;
        private final int version;

        private MemberKey(int account, long dialogId, long userId, int fingerprint, int version) {
            this.account = account;
            this.dialogId = dialogId;
            this.userId = userId;
            this.fingerprint = fingerprint;
            this.version = version;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof MemberKey)) {
                return false;
            }
            MemberKey key = (MemberKey) other;
            return account == key.account
                    && dialogId == key.dialogId
                    && userId == key.userId
                    && fingerprint == key.fingerprint
                    && version == key.version;
        }

        @Override
        public int hashCode() {
            int result = account;
            result = 31 * result + (int) (dialogId ^ (dialogId >>> 32));
            result = 31 * result + (int) (userId ^ (userId >>> 32));
            result = 31 * result + fingerprint;
            result = 31 * result + version;
            return result;
        }
    }

    private static final class Key {

        private final int account;
        private final long dialogId;
        private final int first;
        private final int second;
        private final int third;

        private Key(int account, long dialogId, int first, int second, int third) {
            this.account = account;
            this.dialogId = dialogId;
            this.first = first;
            this.second = second;
            this.third = third;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Key)) {
                return false;
            }
            Key key = (Key) other;
            return account == key.account
                    && dialogId == key.dialogId
                    && first == key.first
                    && second == key.second
                    && third == key.third;
        }

        @Override
        public int hashCode() {
            int result = account;
            result = 31 * result + (int) (dialogId ^ (dialogId >>> 32));
            result = 31 * result + first;
            result = 31 * result + second;
            result = 31 * result + third;
            return result;
        }
    }
}
