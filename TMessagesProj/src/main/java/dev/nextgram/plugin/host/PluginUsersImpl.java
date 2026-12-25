package dev.nextgram.plugin.host;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Users;
import dev.nextgram.plugin.v1.snapshots.UserSnapshot;

final class PluginUsersImpl implements Users {

    private static final int MAX_USERS_BATCH = 100;
    private static final int MAX_SEARCH_RESULTS = 50;

    private final PluginPermissions permissions;

    PluginUsersImpl(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public UserSnapshot getUser(int account, long userId) {
        permissions.require(Permissions.USERS_READ);
        if (!UserConfig.isValidAccount(account) || userId <= 0) {
            return null;
        }
        return MainThreadReads.read(() -> {
            TLRPC.User user = MessagesController.getInstance(account).getUser(userId);
            return user != null ? snapshot(user) : null;
        });
    }

    @Override
    public UserSnapshot getCurrentUser(int account) {
        if (!permissions.isGranted(Permissions.USERS_READ)) {
            permissions.require(Permissions.ACCOUNTS_LIST);
        }
        if (!UserConfig.isValidAccount(account)) {
            return null;
        }
        return MainThreadReads.read(() -> {
            TLRPC.User user = UserConfig.getInstance(account).getCurrentUser();
            return user != null ? snapshot(user) : null;
        });
    }

    @Override
    public List<UserSnapshot> getUsers(int account, long[] userIds) {
        permissions.require(Permissions.USERS_READ);
        if (!UserConfig.isValidAccount(account) || userIds == null || userIds.length == 0) {
            return Collections.emptyList();
        }
        return MainThreadReads.read(() -> {
            MessagesController controller = MessagesController.getInstance(account);
            List<UserSnapshot> result = new ArrayList<>();
            Set<Long> seen = new LinkedHashSet<>();
            for (long userId : userIds) {
                if (userId <= 0 || !seen.add(userId)) {
                    continue;
                }
                TLRPC.User user = controller.getUser(userId);
                if (user != null) {
                    result.add(snapshot(user));
                }
                if (result.size() >= MAX_USERS_BATCH) {
                    break;
                }
            }
            return result;
        });
    }

    @Override
    public List<UserSnapshot> searchUsers(int account, String query, int limit) {
        permissions.require(Permissions.USERS_READ);
        if (!UserConfig.isValidAccount(account) || query == null || limit <= 0) {
            return Collections.emptyList();
        }
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return Collections.emptyList();
        }
        int safeLimit = Math.min(limit, MAX_SEARCH_RESULTS);
        return MainThreadReads.read(() -> {
            MessagesController controller = MessagesController.getInstance(account);
            List<UserSnapshot> result = new ArrayList<>();
            Set<Long> seen = new LinkedHashSet<>();
            for (TLRPC.Dialog dialog : controller.getAllDialogs()) {
                if (dialog == null || dialog.id <= 0 || !seen.add(dialog.id)) {
                    continue;
                }
                TLRPC.User user = controller.getUser(dialog.id);
                if (user == null) {
                    continue;
                }
                String displayName = UserObject.getUserName(user).toLowerCase(Locale.ROOT);
                String username = user.username != null ? user.username.toLowerCase(Locale.ROOT) : "";
                if (displayName.contains(needle) || username.contains(needle)) {
                    result.add(snapshot(user));
                    if (result.size() >= safeLimit) {
                        break;
                    }
                }
            }
            return result;
        });
    }

    @Override
    public String getUserBio(int account, long userId) {
        permissions.require(Permissions.USERS_READ);
        if (!UserConfig.isValidAccount(account) || userId <= 0) {
            return null;
        }
        return MainThreadReads.read(() -> {
            TLRPC.UserFull full = MessagesController.getInstance(account).getUserFull(userId);
            return full != null ? full.about : null;
        });
    }

    static UserSnapshot snapshot(TLRPC.User user) {
        boolean online = user.status instanceof TLRPC.TL_userStatusOnline;
        long lastSeen = 0L;
        if (user.status != null && (online || user.status instanceof TLRPC.TL_userStatusOffline)) {
            lastSeen = Math.max(0L, user.status.expires);
        }
        return new UserSnapshot(
                user.id,
                UserObject.getUserName(user),
                user.username,
                user.bot,
                user.first_name,
                user.last_name,
                user.verified,
                user.premium,
                user.scam,
                user.fake,
                user.mutual_contact,
                online,
                lastSeen
        );
    }
}
