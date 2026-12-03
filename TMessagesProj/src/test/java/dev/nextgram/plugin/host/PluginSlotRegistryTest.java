package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.view.View;

import org.junit.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import dev.nextgram.plugin.v1.android.SlotContext;
import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;

public class PluginSlotRegistryTest {

    private static final class Contribution implements SlotContribution {
        private final String id;
        private final int order;

        private Contribution(String id, int order) {
            this.id = id;
            this.order = order;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public View createView(SlotContext context) {
            return null;
        }

        @Override
        public SlotSpec spec() {
            return SlotSpec.wrapContent().order(order);
        }
    }

    @Test
    public void contributionsAreOrderedByOrderThenRegistration() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        registry.add("first", SlotKey.CHAT_LIST_HEADER, new Contribution("first", 5));
        registry.add("second", SlotKey.CHAT_LIST_HEADER, new Contribution("second", 1));
        registry.add("third", SlotKey.CHAT_LIST_HEADER, new Contribution("third", 1));

        List<PluginSlotRegistry.Entry> entries =
                registry.contributions(SlotKey.CHAT_LIST_HEADER);

        assertEquals(3, entries.size());
        assertEquals("second", entries.get(0).contribution().id());
        assertEquals("third", entries.get(1).contribution().id());
        assertEquals("first", entries.get(2).contribution().id());
        assertTrue(registry.hasAny());
    }

    @Test
    public void duplicateContributionIdIsRejected() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        registry.add("plugin", SlotKey.SETTINGS_HEADER, new Contribution("header", 0));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> registry.add("plugin", SlotKey.SETTINGS_HEADER,
                        new Contribution("header", 1)));

        assertTrue(error.getMessage().contains("already contributes"));
    }

    @Test
    public void sameContributionIdIsAllowedForAnotherPlugin() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        registry.add("first", SlotKey.CHAT_LIST_HEADER, new Contribution("header", 0));
        registry.add("second", SlotKey.CHAT_LIST_HEADER, new Contribution("header", 0));

        assertEquals(2, registry.contributions(SlotKey.CHAT_LIST_HEADER).size());
    }

    @Test
    public void removalRemovesContributionAndReportsEmptiness() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        registry.add("plugin", SlotKey.CHAT_LIST_HEADER, new Contribution("header", 0));

        assertTrue(registry.remove("plugin", SlotKey.CHAT_LIST_HEADER, "header"));
        assertFalse(registry.remove("plugin", SlotKey.CHAT_LIST_HEADER, "header"));
        assertFalse(registry.hasAny());
        assertTrue(registry.contributions(SlotKey.CHAT_LIST_HEADER).isEmpty());
    }

    @Test
    public void removeAllClearsEverySlotOfPlugin() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        registry.add("plugin", SlotKey.CHAT_LIST_HEADER, new Contribution("chat", 0));
        registry.add("plugin", SlotKey.SETTINGS_HEADER, new Contribution("settings", 0));
        registry.add("other", SlotKey.SETTINGS_HEADER, new Contribution("other", 0));

        assertTrue(registry.removeAll("plugin"));

        assertTrue(registry.contributions(SlotKey.CHAT_LIST_HEADER).isEmpty());
        assertEquals(1, registry.contributions(SlotKey.SETTINGS_HEADER).size());
        assertTrue(registry.hasAny());
    }

    @Test
    public void listenerNotifiedOnChanges() {
        PluginSlotRegistry registry = new PluginSlotRegistry();
        AtomicInteger changes = new AtomicInteger();
        registry.setListener(changes::incrementAndGet);

        registry.add("plugin", SlotKey.CHAT_LIST_HEADER, new Contribution("header", 0));
        registry.remove("plugin", SlotKey.CHAT_LIST_HEADER, "header");

        assertEquals(2, changes.get());
    }
}
