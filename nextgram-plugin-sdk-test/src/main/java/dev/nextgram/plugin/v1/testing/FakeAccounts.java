/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import dev.nextgram.plugin.v1.Accounts;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;

public final class FakeAccounts implements Accounts {

    private final PluginPermissions permissions;
    private final List<AccountSnapshot> accounts = new ArrayList<>();
    private int current;

    public FakeAccounts(PluginPermissions permissions) {
        this.permissions = permissions;
        this.accounts.add(new AccountSnapshot(0, "Test Account", true));
    }

    public FakeAccounts add(AccountSnapshot account) {
        accounts.add(account);
        return this;
    }

    public FakeAccounts setCurrent(int current) {
        this.current = current;
        return this;
    }

    @Override
    public List<AccountSnapshot> list() {
        permissions.require(Permissions.ACCOUNTS_LIST);
        return Collections.unmodifiableList(new ArrayList<>(accounts));
    }

    @Override
    public int current() {
        permissions.require(Permissions.ACCOUNTS_LIST);
        return current;
    }
}
