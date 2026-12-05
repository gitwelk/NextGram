package dev.nextgram.plugin.host;

import java.util.List;

public final class PluginAccountEvents {

    private static final AccountActivationGate gate = new AccountActivationGate();

    private PluginAccountEvents() {
    }

    public static void accountActivated(int account) {
        if (!gate.enterActive(account)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.onAccountEvent(account, true);
        }
    }

    public static void accountDeactivated(int account) {
        if (!gate.enterInactive(account)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.onAccountEvent(account, false);
        }
    }

    static void publishActiveAccounts(PluginRuntime runtime) {
        for (int account : gate.activeAccounts()) {
            runtime.onAccountEvent(account, true);
        }
    }

    static List<Integer> activeAccounts() {
        return gate.activeAccounts();
    }
}
