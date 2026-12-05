package dev.nextgram.plugin.host;

import org.telegram.messenger.DialogObject;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;

final class PluginEventGate {

    private PluginEventGate() {
    }

    static boolean allowAccount(int account) {
        if (SharedConfig.appLocked) {
            return false;
        }
        if (!UserConfig.isValidAccount(account)) {
            return false;
        }
        return UserConfig.getInstance(account).isClientActivated();
    }

    static boolean allowDialog(int account, long dialogId) {
        return allowAccount(account) && !DialogObject.isEncryptedDialog(dialogId);
    }

    static boolean allowGlobal() {
        return !SharedConfig.appLocked && UserConfig.getActivatedAccountsCount() > 0;
    }

    static boolean visible(boolean appLocked, boolean accountActivated, boolean secret) {
        return !appLocked && accountActivated && !secret;
    }

    static boolean globalVisible(boolean appLocked, int activatedAccounts) {
        return !appLocked && activatedAccounts > 0;
    }
}
