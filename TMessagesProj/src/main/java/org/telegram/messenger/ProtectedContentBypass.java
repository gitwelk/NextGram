package org.telegram.messenger;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class ProtectedContentBypass {

    private static final Set<Object> OWNERS = Collections.newSetFromMap(new IdentityHashMap<>());
    private static volatile boolean unlocked;

    private ProtectedContentBypass() {
    }

    public static synchronized void setUnlocked(Object owner, boolean enabled) {
        if (owner == null) {
            return;
        }
        boolean changed = enabled ? OWNERS.add(owner) : OWNERS.remove(owner);
        if (changed) {
            updateState();
        }
    }

    public static synchronized void clear(Object owner) {
        if (owner != null && OWNERS.remove(owner)) {
            updateState();
        }
    }

    private static void updateState() {
        boolean now = !OWNERS.isEmpty();
        if (now == unlocked) {
            return;
        }
        unlocked = now;
        AndroidUtilities.runOnUIThread(() -> {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    NotificationCenter.getInstance(a).postNotificationName(
                            NotificationCenter.protectedContentUnlockChanged);
                }
            }
        });
    }

    public static boolean isUnlocked(int account, long dialogId) {
        return unlocked
                && account >= 0
                && account < UserConfig.MAX_ACCOUNT_COUNT
                && dialogId != 0
                && !DialogObject.isEncryptedDialog(dialogId)
                && !DialogObject.isFolderDialogId(dialogId);
    }

    public static boolean isNoForwards(int account, MessageObject message) {
        return message != null
                && message.messageOwner != null
                && message.messageOwner.noforwards
                && !isUnlocked(account, message.getDialogId());
    }
}
