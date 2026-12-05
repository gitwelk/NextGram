package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public class PluginOverlayPermissionTest {

    private static final String MANIFEST = "{"
            + "\"format\":\"ngp\","
            + "\"formatVersion\":1,"
            + "\"id\":\"dev.example.mascot\","
            + "\"name\":\"Mascot\","
            + "\"version\":\"1.0.0\","
            + "\"versionCode\":1,"
            + "\"kind\":\"code\","
            + "\"api\":1,"
            + "\"platforms\":[\"android\"],"
            + "\"entrypoints\":{\"android\":\"dev.example.mascot.MascotPlugin\"},"
            + "\"description\":\"A mascot\","
            + "\"author\":{\"name\":\"Example\"},"
            + "\"license\":\"MIT\","
            + "\"icon\":\"assets/icon.png\","
            + "\"permissions\":[\"ui.overlay\"]"
            + "}";

    @Test
    public void registersOverlayAsHighRiskAndOffByDefault() {
        assertTrue(Permissions.isKnown(Permissions.UI_OVERLAY));
        assertEquals(Permissions.Risk.HIGH, Permissions.risk(Permissions.UI_OVERLAY));
        assertFalse(Permissions.isDefaultGranted(Permissions.UI_OVERLAY));
        assertTrue(Permissions.requiresMinHost(Permissions.UI_OVERLAY));
    }

    @Test
    public void manifestRequiresMinHostForOverlayPackages() {
        try {
            PluginManifest.parse(MANIFEST, entries(), "13.4.3");
            fail("Expected a minHost requirement");
        } catch (PluginFormatException exception) {
            assertEquals("E_UNSUPPORTED_API", exception.code());
        }
    }

    @Test
    public void manifestAcceptsOverlayWithMinHost() throws Exception {
        String json = MANIFEST.replace(
                "\"license\"", "\"minHost\":\">=13.4.0\",\"license\"");
        PluginManifest manifest = PluginManifest.parse(json, entries(), "13.4.3");
        assertTrue(manifest.permissions().contains(Permissions.UI_OVERLAY));
    }

    private static Set<String> entries() {
        Set<String> entries = new LinkedHashSet<>();
        entries.add("plugin.json");
        entries.add("android/dex/classes.dex");
        entries.add("assets/icon.png");
        return entries;
    }
}
