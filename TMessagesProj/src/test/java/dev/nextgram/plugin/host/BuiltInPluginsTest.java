package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import dev.nextgram.plugin.v1.Permissions;

public class BuiltInPluginsTest {

    @Test
    public void pluginManagerDefinitionIsDeclared() {
        BuiltInPlugins.Definition definition = definition("app.nextgram.builtin.pluginmanager");
        assertEquals("dev.nextgram.builtin.pluginmanager.PluginManagerPlugin", definition.entryPoint);
        assertTrue(definition.core);
        assertTrue(definition.permissions.contains(Permissions.UI_SETTINGS));
    }

    @Test
    public void communityDefinitionIsDeclared() {
        BuiltInPlugins.Definition definition = definition("app.nextgram.builtin.community");
        assertEquals("dev.nextgram.builtin.community.CommunityPlugin", definition.entryPoint);
        assertFalse(definition.core);
        assertTrue(definition.permissions.contains(Permissions.UI_SETTINGS));
    }

    private static BuiltInPlugins.Definition definition(String id) {
        for (BuiltInPlugins.Definition definition : BuiltInPlugins.all()) {
            if (definition.id.equals(id)) {
                return definition;
            }
        }
        throw new AssertionError("Missing built-in plugin: " + id);
    }
}
