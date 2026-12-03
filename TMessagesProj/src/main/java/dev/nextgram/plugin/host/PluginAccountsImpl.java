package dev.nextgram.plugin.host;

import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.Accounts;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginPermissions;
import dev.nextgram.plugin.v1.snapshots.AccountSnapshot;

final class PluginAccountsImpl implements Accounts {

    private final PluginPermissions permissions;

    PluginAccountsImpl(PluginPermissions permissions) {
        this.permissions = permissions;
    }

    @Override
    public List<AccountSnapshot> list() {
        permissions.require(Permissions.ACCOUNTS_LIST);
        return MainThreadReads.read(PluginAccountsImpl::snapshots);
    }

    @Override
    public int current() {
        permissions.require(Permissions.ACCOUNTS_LIST);
        return MainThreadReads.read(PluginAccountsImpl::currentAccount);
    }

    private static List<AccountSnapshot> snapshots() {
        List<AccountSnapshot> result = new ArrayList<>();
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            UserConfig config = UserConfig.getInstance(account);
            if (!config.isClientActivated()) {
                continue;
            }
            TLRPC.User user = config.getCurrentUser();
            if (user == null) {
                continue;
            }
            result.add(new AccountSnapshot(account, UserObject.getUserName(user), true));
        }
        return result;
    }

    private static int currentAccount() {
        if (UserConfig.isValidAccount(UserConfig.selectedAccount)) {
            return UserConfig.selectedAccount;
        }
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (UserConfig.isValidAccount(account)) {
                return account;
            }
        }
        return -1;
    }
}
