package dev.nextgram.plugin.host;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public class PluginConsentPolicyTest {

    @Test
    public void criticalAndHighRiskSurfacesRequireExplicitConfirmation() {
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.MESSAGES_AUTOMATION));
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.INTERNAL_ACCESS));
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.MESSAGES_BACKGROUND));
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.CHATS_ADMIN));
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.UI_SCREENS));
        assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.UI_OVERLAY));
        assertFalse(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.UI_SETTINGS));
        assertFalse(PluginConsentPolicy.requiresExplicitConfirmation(Permissions.MESSAGES_READ));
    }

    @Test
    public void criticalPermissionsAreNotDefaultGranted() {
        for (String permission : Arrays.asList(
                Permissions.MESSAGES_AUTOMATION,
                Permissions.INTERNAL_ACCESS,
                Permissions.MESSAGES_BACKGROUND,
                Permissions.CHATS_ADMIN
        )) {
            assertFalse(Permissions.isDefaultGranted(permission));
            assertTrue(PluginConsentPolicy.requiresExplicitConfirmation(permission));
        }
        assertTrue(Permissions.isDefaultGranted(Permissions.UI_SETTINGS));
        assertFalse(Permissions.isDefaultGranted(Permissions.UI_SCREENS));
        assertFalse(Permissions.isDefaultGranted(Permissions.UI_OVERLAY));
    }

    @Test
    public void installListsEveryRequestedCriticalPermission() {
        List<String> requested = Arrays.asList(
                Permissions.UI_SETTINGS,
                Permissions.MESSAGES_AUTOMATION,
                Permissions.UI_SCREENS,
                Permissions.INTERNAL_ACCESS
        );
        List<String> required = PluginConsentPolicy.explicitConfirmationRequired(
                requested,
                Collections.emptySet()
        );
        assertEquals(
                Arrays.asList(Permissions.MESSAGES_AUTOMATION, Permissions.UI_SCREENS, Permissions.INTERNAL_ACCESS),
                required
        );
    }

    @Test
    public void previouslyGrantedCriticalPermissionNeedsNoNewConfirmation() {
        Set<String> granted = new LinkedHashSet<>(Arrays.asList(
                Permissions.MESSAGES_AUTOMATION,
                Permissions.UI_SETTINGS
        ));
        List<String> required = PluginConsentPolicy.explicitConfirmationRequired(
                Arrays.asList(Permissions.UI_SETTINGS, Permissions.MESSAGES_AUTOMATION, Permissions.MESSAGES_READ),
                granted
        );
        assertTrue(required.isEmpty());
    }

    @Test
    public void updateNeedsConfirmationOnlyForNewCriticalPermissions() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(
                new LinkedHashSet<>(Arrays.asList(
                        Permissions.UI_SETTINGS,
                        Permissions.MESSAGES_AUTOMATION
                )),
                Arrays.asList(
                        Permissions.UI_SETTINGS,
                        Permissions.MESSAGES_AUTOMATION,
                        Permissions.MESSAGES_READ,
                        Permissions.INTERNAL_ACCESS
                )
        );
        List<String> required = PluginConsentPolicy.newlyAddedCritical(diff);
        assertEquals(Collections.singletonList(Permissions.INTERNAL_ACCESS), required);
        assertTrue(PluginConsentPolicy.newlyAddedCritical(null).isEmpty());
    }

    @Test
    public void updateWithoutNewCriticalPermissionsPassesTheGate() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(
                new LinkedHashSet<>(Arrays.asList(Permissions.UI_SETTINGS)),
                Arrays.asList(Permissions.UI_SETTINGS, Permissions.MESSAGES_READ)
        );
        assertTrue(PluginConsentPolicy.newlyAddedCritical(diff).isEmpty());
    }

    @Test
    public void updateAddingHighRiskSurfaceUsesTheSameGate() {
        PluginPermissionDiff diff = PluginPermissionDiff.between(
                new LinkedHashSet<>(Arrays.asList(Permissions.UI_SETTINGS)),
                Arrays.asList(Permissions.UI_SETTINGS, Permissions.UI_OVERLAY)
        );
        assertEquals(
                Collections.singletonList(Permissions.UI_OVERLAY),
                PluginConsentPolicy.newlyAddedCritical(diff)
        );
    }

    @Test
    public void displayOrderPutsTheHighestRiskFirst() {
        List<String> sorted = PluginConsentPolicy.sortedForDisplay(Arrays.asList(
                Permissions.UI_SCREENS,
                Permissions.UI_SETTINGS,
                Permissions.INTERNAL_ACCESS,
                Permissions.MESSAGES_READ
        ));
        assertEquals(Permissions.INTERNAL_ACCESS, sorted.get(0));
        assertEquals(Permissions.MESSAGES_READ, sorted.get(1));
        assertEquals(Permissions.UI_SCREENS, sorted.get(2));
        assertEquals(Permissions.UI_SETTINGS, sorted.get(3));
    }
}
