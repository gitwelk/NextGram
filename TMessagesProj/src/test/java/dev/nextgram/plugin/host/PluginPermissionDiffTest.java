package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public class PluginPermissionDiffTest {

    @Test
    public void reportsAddedRemovedAndUnchanged() {
        Set<String> previous = set(Permissions.UI_SETTINGS, Permissions.MESSAGES_READ);
        List<String> next = Arrays.asList(
                Permissions.MESSAGES_READ,
                Permissions.NETWORK,
                Permissions.UI_SETTINGS,
                Permissions.MESSAGES_SEND
        );

        PluginPermissionDiff diff = PluginPermissionDiff.between(previous, next);

        assertEquals(Arrays.asList(Permissions.NETWORK, Permissions.MESSAGES_SEND), diff.added());
        assertTrue(diff.removed().isEmpty());
        assertEquals(Arrays.asList(Permissions.MESSAGES_READ, Permissions.UI_SETTINGS), diff.unchanged());
        assertTrue(diff.hasChanges());
    }

    @Test
    public void reportsRemovedPermissions() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(
                set(Permissions.UI_SETTINGS, Permissions.MESSAGES_READ),
                Arrays.asList(Permissions.UI_SETTINGS)
        );
        assertEquals(Arrays.asList(Permissions.MESSAGES_READ), diff.removed());
        assertEquals(Arrays.asList(Permissions.UI_SETTINGS), diff.unchanged());
        assertTrue(diff.added().isEmpty());
    }

    @Test
    public void reportsNoChanges() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(
                set(Permissions.UI_SETTINGS),
                Arrays.asList(Permissions.UI_SETTINGS)
        );
        assertFalse(diff.hasChanges());
        assertTrue(diff.added().isEmpty());
        assertTrue(diff.removed().isEmpty());
        assertEquals(Arrays.asList(Permissions.UI_SETTINGS), diff.unchanged());
    }

    @Test
    public void handlesEmptySets() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(set(), Arrays.asList());
        assertFalse(diff.hasChanges());
        assertTrue(diff.unchanged().isEmpty());
    }

    private static Set<String> set(String... values) {
        return new LinkedHashSet<>(Arrays.asList(values));
    }
}
