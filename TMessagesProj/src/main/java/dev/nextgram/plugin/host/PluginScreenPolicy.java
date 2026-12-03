package dev.nextgram.plugin.host;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public final class PluginScreenPolicy {

    private static final String PLUGIN_SURFACE_PREFIX = "dev.nextgram.plugin.";
    private static final String PLUGIN_OWNED_SCREEN_CLASS =
            "dev.nextgram.plugin.host.PluginScreenHostFragment";
    private static final Set<String> PROTECTED_CLASSES;

    static {
        Set<String> classes = new LinkedHashSet<>(Arrays.asList(
                "org.telegram.ui.LoginActivity",
                "org.telegram.ui.IntroActivity",
                "org.telegram.ui.PasscodeActivity",
                "org.telegram.ui.TwoStepVerificationActivity",
                "org.telegram.ui.PasskeysActivity",
                "org.telegram.ui.PaymentFormActivity",
                "org.telegram.ui.Wallet.WalletActivity",
                "org.telegram.ui.PremiumPreviewFragment",
                "org.telegram.ui.PassportActivity",
                "org.telegram.ui.CallActivity",
                "org.telegram.ui.GroupCallActivity"
        ));
        PROTECTED_CLASSES = Collections.unmodifiableSet(classes);
    }

    private PluginScreenPolicy() {
    }

    public static boolean isProtectedSurface(String className) {
        if (className == null) {
            return true;
        }
        return PROTECTED_CLASSES.contains(className)
                || className.startsWith(PLUGIN_SURFACE_PREFIX);
    }

    public static boolean isPluginOwnedScreen(String className) {
        return PLUGIN_OWNED_SCREEN_CLASS.equals(className);
    }

    public static boolean allows(
            String className,
            boolean appLocked,
            int activatedAccounts,
            boolean accountActivated,
            boolean secretChat,
            boolean previewMode
    ) {
        return allowsState(
                appLocked,
                activatedAccounts,
                accountActivated,
                secretChat,
                previewMode
        ) && !isProtectedSurface(className);
    }

    public static boolean allowsNavigation(
            String className,
            boolean appLocked,
            int activatedAccounts,
            boolean accountActivated,
            boolean secretChat,
            boolean previewMode
    ) {
        return allowsState(
                appLocked,
                activatedAccounts,
                accountActivated,
                secretChat,
                previewMode
        ) && (isPluginOwnedScreen(className) || !isProtectedSurface(className));
    }

    private static boolean allowsState(
            boolean appLocked,
            int activatedAccounts,
            boolean accountActivated,
            boolean secretChat,
            boolean previewMode
    ) {
        return !appLocked
                && activatedAccounts > 0
                && accountActivated
                && !secretChat
                && !previewMode;
    }
}
