package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.android.DeclarativeOverlayAdapter;
import dev.nextgram.plugin.v1.android.OverlayContext;
import dev.nextgram.plugin.v1.android.OverlayHost;
import dev.nextgram.plugin.v1.android.OverlaySpec;
import dev.nextgram.plugin.v1.ui.declarative.UiNode;

public class PluginOverlayRegistryTest {

    @Test
    public void rejectsTheFourthOverlayForOnePlugin() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        registry.add("dev.example.one", spec("a"), overlay());
        registry.add("dev.example.one", spec("b"), overlay());
        registry.add("dev.example.one", spec("c"), overlay());
        assertEquals(OverlayHost.MAX_OVERLAYS_PER_PLUGIN, registry.count("dev.example.one"));
        try {
            registry.add("dev.example.one", spec("d"), overlay());
            fail("Expected a limit rejection");
        } catch (IllegalArgumentException expected) {
        }
        assertEquals(3, registry.size());
    }

    @Test
    public void rejectsDuplicateOverlayIdsButAllowsTheSameIdForAnotherPlugin() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        registry.add("dev.example.one", spec("mascot"), overlay());
        try {
            registry.add("dev.example.one", spec("mascot"), overlay());
            fail("Expected a duplicate rejection");
        } catch (IllegalArgumentException expected) {
        }
        registry.add("dev.example.two", spec("mascot"), overlay());
        assertEquals(2, registry.size());
    }

    @Test
    public void removesAllOverlaysOfUnloadedPlugin() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        registry.add("dev.example.one", spec("a"), overlay());
        registry.add("dev.example.one", spec("b"), overlay());
        registry.add("dev.example.two", spec("a"), overlay());

        assertTrue(registry.removeAll("dev.example.one"));
        assertEquals(0, registry.count("dev.example.one"));
        assertEquals(1, registry.size());
        assertNotNull(registry.entry("dev.example.two", "a"));
        assertFalse(registry.removeAll("dev.example.one"));
    }

    @Test
    public void revocationDropsEntriesWithoutPermission() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        registry.add("dev.example.allowed", spec("a"), overlay());
        registry.add("dev.example.revoked", spec("b"), overlay());

        assertTrue(registry.removeIfMissingPermission(
                pluginId -> pluginId.equals("dev.example.allowed")));
        assertNotNull(registry.entry("dev.example.allowed", "a"));
        assertNull(registry.entry("dev.example.revoked", "b"));
        assertEquals(1, registry.size());
    }

    @Test
    public void rejectsOverlayIdsContainingPathSeparators() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        try {
            registry.add("dev.example.one", spec("evil/id"), overlay());
            fail("Expected a path separator rejection");
        } catch (IllegalArgumentException expected) {
        }
        assertEquals(0, registry.size());
        assertNull(registry.entry("dev.example.one", "evil/id"));
    }

    @Test
    public void rejectsOversizedAndMalformedOverlayIds() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        String oversized = "a".repeat(65);
        try {
            registry.add("dev.example.one", spec(oversized), overlay());
            fail("Expected an oversized id rejection");
        } catch (IllegalArgumentException expected) {
        }
        try {
            registry.add("dev.example.one", spec("-leading"), overlay());
            fail("Expected a malformed id rejection");
        } catch (IllegalArgumentException expected) {
        }
        assertEquals(0, registry.size());
    }

    @Test
    public void acceptsDocumentedOverlayIdCharacters() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        registry.add("dev.example.one", spec("Mascot_1.0-beta"), overlay());
        assertEquals(1, registry.size());
        assertNotNull(registry.entry("dev.example.one", "Mascot_1.0-beta"));
        registry.add("dev.example.two", spec("a".repeat(64)), overlay());
        assertEquals(2, registry.size());
    }

    @Test
    public void notifiesListenerOnEveryChange() {
        PluginOverlayRegistry registry = new PluginOverlayRegistry();
        AtomicInteger changes = new AtomicInteger();
        registry.setListener(changes::incrementAndGet);

        registry.add("dev.example.one", spec("a"), overlay());
        registry.remove("dev.example.one", "a");
        registry.add("dev.example.one", spec("b"), overlay());
        registry.removeAll("dev.example.one");

        assertEquals(4, changes.get());
    }

    private static OverlaySpec spec(String id) {
        return OverlaySpec.builder(id).sizeDp(72, 72).build();
    }

    private static DeclarativeOverlayAdapter overlay() {
        return new DeclarativeOverlayAdapter() {
            @Override
            public UiNode createTree(OverlayContext context) {
                return UiNode.text("test");
            }
        };
    }
}
