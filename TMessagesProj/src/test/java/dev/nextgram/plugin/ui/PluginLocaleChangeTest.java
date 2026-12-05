package dev.nextgram.plugin.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PluginLocaleChangeTest {

    @Test
    public void reportsTheFirstObservation() {
        assertTrue(new PluginLocaleChange().changed("en", 0));
    }

    @Test
    public void ignoresANewMarkerWithTheSameLocaleAndDirection() {
        PluginLocaleChange change = new PluginLocaleChange();

        assertTrue(change.changed("en", 0));
        assertFalse(change.changed("en", 0));
    }

    @Test
    public void reportsLocaleAndDirectionChanges() {
        PluginLocaleChange change = new PluginLocaleChange();

        assertTrue(change.changed("en", 0));
        assertTrue(change.changed("ru", 0));
        assertFalse(change.changed("ru", 0));
        assertTrue(change.changed("ru", 1));
    }
}
