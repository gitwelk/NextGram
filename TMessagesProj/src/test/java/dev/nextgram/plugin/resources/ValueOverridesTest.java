package dev.nextgram.plugin.resources;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.nextgram.plugin.v1.host.FontRole;

public class ValueOverridesTest {

    @Test
    public void keepsPerRoleFallbackWhenLoadFails() {
        ValueOverrides<FontRole, String> overrides = new ValueOverrides<>();
        Map<FontRole, String> previous = new LinkedHashMap<>();
        previous.put(FontRole.REGULAR, "previous-regular");
        previous.put(FontRole.BOLD, "previous-bold");
        overrides.replace(previous, null);

        Map<FontRole, String> candidate = new LinkedHashMap<>();
        candidate.put(FontRole.REGULAR, null);
        candidate.put(FontRole.BOLD, "new-bold");
        overrides.replace(candidate, previous);

        assertEquals("previous-regular", overrides.active(FontRole.REGULAR));
        assertEquals("new-bold", overrides.active(FontRole.BOLD));
        assertNull(overrides.active(FontRole.MEDIUM));
    }

    @Test
    public void resetClearsEveryRole() {
        ValueOverrides<FontRole, String> overrides = new ValueOverrides<>();
        Map<FontRole, String> candidate = new LinkedHashMap<>();
        candidate.put(FontRole.MEDIUM, "plugin-medium");
        overrides.replace(candidate, null);

        overrides.clear();

        assertTrue(overrides.isEmpty());
        assertNull(overrides.active(FontRole.MEDIUM));
    }

    @Test
    public void resolvesStringsAndIconsByKey() {
        ValueOverrides<String, String> strings = new ValueOverrides<>();
        Map<String, String> requested = new LinkedHashMap<>();
        requested.put("app.name", "Plugin Gram");
        requested.put("tab.chats", "Chats!");
        strings.replace(requested, null);

        assertEquals("Plugin Gram", strings.active("app.name"));
        assertEquals("Chats!", strings.active("tab.chats"));
        assertNull(strings.active("settings.title"));

        ValueOverrides<String, String> icons = new ValueOverrides<>();
        Map<String, String> iconRequest = new LinkedHashMap<>();
        iconRequest.put("tab.chat", "/cache/tab.png");
        icons.replace(iconRequest, null);

        assertEquals("/cache/tab.png", icons.active("tab.chat"));
        assertNull(icons.active("settings.icon"));
    }

    @Test
    public void rejectsProtectedAndUnknownKeys() {
        assertFalse(StringAllowlist.isAllowed("plugin_manager.reset"));
        assertFalse(StringAllowlist.isAllowed("login.code"));
        assertFalse(StringAllowlist.isAllowed("passcode.title"));
        assertFalse(StringAllowlist.isAllowed("plugin.ui."));
        assertTrue(StringAllowlist.isAllowed("plugin.ui.entry"));

        assertFalse(IconCatalogue.isAllowed("tab.unknown"));
        assertTrue(IconCatalogue.isAllowed("tab.chat"));
    }
}
