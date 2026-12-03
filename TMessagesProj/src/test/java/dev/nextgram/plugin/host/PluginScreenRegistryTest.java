package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.android.PluginScreenFactory;
import dev.nextgram.plugin.v1.android.ScreenKey;

public class PluginScreenRegistryTest {

    private static PluginScreenFactory factory() {
        return () -> null;
    }

    @Test
    public void topProviderWins() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        PluginScreenFactory first = factory();
        PluginScreenFactory second = factory();

        registry.register("first", ScreenKey.CHAT_LIST, first);
        registry.register("second", ScreenKey.CHAT_LIST, second);

        assertSame(second, registry.provider(ScreenKey.CHAT_LIST).factory());
        assertEquals(2, registry.providers(ScreenKey.CHAT_LIST).size());
        assertTrue(registry.hasAny());
    }

    @Test
    public void duplicateRegistrationBySamePluginIsRejected() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        registry.register("plugin", ScreenKey.CHAT_LIST, factory());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> registry.register("plugin", ScreenKey.CHAT_LIST, factory()));

        assertTrue(error.getMessage().contains("already replaces"));
    }

    @Test
    public void removingTopRestoresPreviousProvider() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        PluginScreenFactory first = factory();
        PluginScreenFactory second = factory();
        registry.register("first", ScreenKey.CHAT_LIST, first);
        registry.register("second", ScreenKey.CHAT_LIST, second);

        assertTrue(registry.remove("second", ScreenKey.CHAT_LIST));
        assertSame(first, registry.provider(ScreenKey.CHAT_LIST).factory());
    }

    @Test
    public void removingAllProvidersRestoresStock() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        registry.register("first", ScreenKey.CHAT_LIST, factory());
        registry.register("second", ScreenKey.CHAT_LIST, factory());

        assertTrue(registry.removeAll("first"));
        assertTrue(registry.removeAll("second"));

        assertNull(registry.provider(ScreenKey.CHAT_LIST));
        assertFalse(registry.hasAny());
        assertTrue(registry.providers(ScreenKey.CHAT_LIST).isEmpty());
    }

    @Test
    public void removeAllClearsEveryScreenOfPlugin() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        registry.register("plugin", ScreenKey.CHAT_LIST, factory());
        registry.register("plugin", ScreenKey.SETTINGS, factory());
        registry.register("other", ScreenKey.PROFILE, factory());

        assertTrue(registry.removeAll("plugin"));

        assertNull(registry.provider(ScreenKey.CHAT_LIST));
        assertNull(registry.provider(ScreenKey.SETTINGS));
        assertTrue(registry.hasAny());
        assertEquals("other", registry.provider(ScreenKey.PROFILE).pluginId());
    }

    @Test
    public void listenerNotifiedOnChanges() {
        PluginScreenRegistry registry = new PluginScreenRegistry();
        AtomicInteger changes = new AtomicInteger();
        registry.setListener(changes::incrementAndGet);

        registry.register("plugin", ScreenKey.CHAT_LIST, factory());
        registry.remove("plugin", ScreenKey.CHAT_LIST);
        registry.remove("plugin", ScreenKey.CHAT_LIST);

        assertEquals(2, changes.get());
    }
}
