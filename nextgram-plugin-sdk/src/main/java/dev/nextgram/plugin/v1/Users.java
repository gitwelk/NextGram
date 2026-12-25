/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1;

import java.util.List;

import dev.nextgram.plugin.v1.snapshots.UserSnapshot;

public interface Users {

    UserSnapshot getUser(int account, long userId);

    UserSnapshot getCurrentUser(int account);

    List<UserSnapshot> getUsers(int account, long[] userIds);

    List<UserSnapshot> searchUsers(int account, String query, int limit);

    String getUserBio(int account, long userId);
}
