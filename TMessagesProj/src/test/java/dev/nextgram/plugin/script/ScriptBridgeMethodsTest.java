package dev.nextgram.plugin.script;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScriptBridgeMethodsTest {

    @Test
    public void acceptsAllIntegrationAndHostPrefixes() {
        String[] methods = {
                "files.list",
                "files.read",
                "files.write",
                "clipboard.read",
                "clipboard.write",
                "location.lastKnown",
                "location.requestCurrent",
                "contacts.list",
                "webSockets.connect",
                "webSockets.sendText",
                "accounts.list",
                "accounts.current",
                "users.getUser",
                "users.getCurrentUser",
                "users.searchUsers",
                "users.getUserBio",
                "ui.invalidate",
                "ui.showToast",
                "ui.showConfirm",
                "ui.showInput",
                "ui.showChoice",
                "ui.pickChat",
                "ui.copyToClipboard",
                "privacy.setHideTyping",
                "deletedMessages.stats",
                "protectedContent.isProtected",
                "fonts.applyFromUri",
                "wallpapers.setBlur",
                "screens.openCustom",
                "chats.searchDialogs",
                "chats.pinDialog",
                "chats.muteDialog",
                "chats.archiveDialog",
                "contributions.messageMenu",
                "scheduler.cancel"
        };
        for (String method : methods) {
            assertTrue("Expected known bridge method: " + method, ScriptBridgeMethods.isKnown(method));
        }
    }

    @Test
    public void rejectsUnknownMethods() {
        assertFalse(ScriptBridgeMethods.isKnown("runtime.exec"));
        assertFalse(ScriptBridgeMethods.isKnown("reflection.invoke"));
        assertFalse(ScriptBridgeMethods.isKnown(""));
        assertFalse(ScriptBridgeMethods.isKnown(null));
    }
}
