package dev.nextgram.plugin.host;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginScreenPolicyTest {

    @Test
    public void ordinaryStockSurfaceIsAllowed() {
        assertTrue(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 2, true, false, false));
    }

    @Test
    public void lockedAppBlocksEverySurface() {
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", true, 2, true, false, false));
    }

    @Test
    public void noActivatedAccountBlocksEverySurface() {
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 0, true, false, false));
    }

    @Test
    public void inactiveFragmentAccountBlocksEverySurface() {
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 2, false, false, false));
    }

    @Test
    public void secretChatAndPreviewAreBlocked() {
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.ChatActivity", false, 2, true, true, false));
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 2, true, false, true));
    }

    @Test
    public void authenticationAndPaymentClassesAreProtected() {
        String[] classes = {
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
        };
        for (String className : classes) {
            assertTrue(className, PluginScreenPolicy.isProtectedSurface(className));
            assertFalse(className, PluginScreenPolicy.allows(
                    className, false, 2, true, false, false));
        }
    }

    @Test
    public void pluginManagerAndPluginSurfacesAreProtected() {
        String[] classes = {
                "dev.nextgram.plugin.ui.NextGramPluginsActivity",
                "dev.nextgram.plugin.ui.NextGramPluginDetailsActivity",
                "dev.nextgram.plugin.ui.NextGramPluginInstallActivity",
                "dev.nextgram.plugin.host.PluginScreenHostFragment"
        };
        for (String className : classes) {
            assertTrue(className, PluginScreenPolicy.isProtectedSurface(className));
            assertFalse(className, PluginScreenPolicy.allows(
                    className, false, 2, true, false, false));
        }
    }

    @Test
    public void overlaySurfacePolicyHidesProtectedAndInactiveSurfaces() {
        assertTrue(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 1, true, false, false));
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.ChatActivity", false, 1, true, true, false));
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", true, 1, true, false, false));
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 1, false, false, false));
        assertFalse(PluginScreenPolicy.allows(
                "org.telegram.ui.DialogsActivity", false, 1, true, false, true));
    }

    @Test
    public void pluginOwnedScreenAllowsStockNavigation() {
        String className = "dev.nextgram.plugin.host.PluginScreenHostFragment";

        assertTrue(PluginScreenPolicy.isPluginOwnedScreen(className));
        assertTrue(PluginScreenPolicy.allowsNavigation(
                className, false, 2, true, false, false));
        assertFalse(PluginScreenPolicy.allows(
                className, false, 2, true, false, false));
        assertTrue(PluginScreenPolicy.allowsNavigation(
                "org.telegram.ui.DialogsActivity", false, 2, true, false, false));
    }

    @Test
    public void pluginOwnedScreenNavigationKeepsSecurityGuards() {
        String hostFragment = "dev.nextgram.plugin.host.PluginScreenHostFragment";

        assertFalse(PluginScreenPolicy.allowsNavigation(
                hostFragment, true, 2, true, false, false));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                hostFragment, false, 0, true, false, false));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                hostFragment, false, 2, false, false, false));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                hostFragment, false, 2, true, true, false));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                hostFragment, false, 2, true, false, true));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                "org.telegram.ui.LoginActivity", false, 2, true, false, false));
        assertFalse(PluginScreenPolicy.allowsNavigation(
                "dev.nextgram.plugin.ui.NextGramPluginsActivity", false, 2, true, false, false));
        assertFalse(PluginScreenPolicy.isPluginOwnedScreen(
                "dev.nextgram.plugin.ui.NextGramPluginsActivity"));
    }
}
