/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.Users;
import dev.nextgram.plugin.v1.snapshots.UserSnapshot;

public final class FakeUsers implements Users {

    private final PluginPermissions permissions;
    private final Map<Long, UserSnapshot> users = new LinkedHashMap<>();
    private final Map<Long, String> bios = new LinkedHashMap<>();
    private long currentUserId;

    public FakeUsers(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    public FakeUsers add(UserSnapshot user) {
        users.put(user.id(), user);
        return this;
    }

    public FakeUsers setBio(long userId, String bio) {
        bios.put(userId, bio);
        return this;
    }

    public FakeUsers setCurrentUserId(long userId) {
        this.currentUserId = userId;
        return this;
    }

    @Override
    public UserSnapshot getUser(int account, long userId) {
        permissions.require(Permissions.USERS_READ);
        return users.get(userId);
    }

    @Override
    public UserSnapshot getCurrentUser(int account) {
        if (!permissions.isGranted(Permissions.USERS_READ)) {
            permissions.require(Permissions.ACCOUNTS_LIST);
        }
        return users.get(currentUserId);
    }

    @Override
    public List<UserSnapshot> getUsers(int account, long[] userIds) {
        permissions.require(Permissions.USERS_READ);
        if (userIds == null || userIds.length == 0) {
            return Collections.emptyList();
        }
        List<UserSnapshot> result = new ArrayList<>();
        for (long userId : userIds) {
            UserSnapshot user = users.get(userId);
            if (user != null) {
                result.add(user);
            }
        }
        return result;
    }

    @Override
    public List<UserSnapshot> searchUsers(int account, String query, int limit) {
        permissions.require(Permissions.USERS_READ);
        String needle = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        if (needle.isEmpty() || limit <= 0) {
            return Collections.emptyList();
        }
        List<UserSnapshot> result = new ArrayList<>();
        for (UserSnapshot user : users.values()) {
            String name = user.displayName().toLowerCase(Locale.ROOT);
            String username = user.username() != null ? user.username().toLowerCase(Locale.ROOT) : "";
            if (name.contains(needle) || username.contains(needle)) {
                result.add(user);
                if (result.size() >= Math.min(limit, 50)) {
                    break;
                }
            }
        }
        return result;
    }

    @Override
    public String getUserBio(int account, long userId) {
        permissions.require(Permissions.USERS_READ);
        return bios.get(userId);
    }
}
