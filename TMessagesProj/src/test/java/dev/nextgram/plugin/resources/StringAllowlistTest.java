package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StringAllowlistTest {

    @Test
    public void acceptsDocumentedKeys() {
        assertTrue(StringAllowlist.isAllowed("app.name"));
        assertTrue(StringAllowlist.isAllowed("settings.title"));
        assertTrue(StringAllowlist.isAllowed("settings.general"));
        assertTrue(StringAllowlist.isAllowed("chat_list.title"));
        assertTrue(StringAllowlist.isAllowed("tab.chats"));
        assertTrue(StringAllowlist.isAllowed("tab.contacts"));
        assertTrue(StringAllowlist.isAllowed("profile.title"));
    }

    @Test
    public void acceptsPluginScopedKeys() {
        assertTrue(StringAllowlist.isAllowed("plugin.ui.home.title"));
        assertTrue(StringAllowlist.isAllowed("plugin.ui.settings.section"));
    }

    @Test
    public void rejectsDeniedPrefixes() {
        assertFalse(StringAllowlist.isAllowed("login.title"));
        assertFalse(StringAllowlist.isAllowed("passcode.prompt"));
        assertFalse(StringAllowlist.isAllowed("payment.card"));
        assertFalse(StringAllowlist.isAllowed("permission.request"));
        assertFalse(StringAllowlist.isAllowed("consent.text"));
        assertFalse(StringAllowlist.isAllowed("warning.delete"));
        assertFalse(StringAllowlist.isAllowed("secret.chat"));
        assertFalse(StringAllowlist.isAllowed("plugin_manager.title"));
    }

    @Test
    public void rejectsUnknownAndMalformedKeys() {
        assertFalse(StringAllowlist.isAllowed("unknown.key"));
        assertFalse(StringAllowlist.isAllowed("plugin.ui."));
        assertFalse(StringAllowlist.isAllowed("plugin.ui"));
        assertFalse(StringAllowlist.isAllowed("plugin.ui.a b"));
        assertFalse(StringAllowlist.isAllowed(""));
        assertFalse(StringAllowlist.isAllowed(null));
    }
}
