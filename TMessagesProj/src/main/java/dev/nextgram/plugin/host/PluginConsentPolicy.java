package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public final class PluginConsentPolicy {

    private PluginConsentPolicy() {
    }

    public static boolean requiresExplicitConfirmation(String permission, PluginPermissionMode mode) {
        return permission != null && mode.requiresExplicitConfirmation(permission);
    }

    public static List<String> explicitConfirmationRequired(
            List<String> requested,
            Set<String> alreadyGranted,
            PluginPermissionMode mode
    ) {
        Set<String> granted = alreadyGranted != null ? alreadyGranted : Collections.emptySet();
        List<String> required = new ArrayList<>();
        for (String permission : requested) {
            if (requiresExplicitConfirmation(permission, mode) && !granted.contains(permission)) {
                required.add(permission);
            }
        }
        return required;
    }

    public static List<String> newlyAddedCritical(PluginPermissionDiff diff, PluginPermissionMode mode) {
        if (diff == null) {
            return Collections.emptyList();
        }
        return explicitConfirmationRequired(diff.added(), Collections.emptySet(), mode);
    }

    public static List<String> sortedForDisplay(List<String> permissions) {
        List<String> copy = new ArrayList<>(permissions);
        Collections.sort(copy, (left, right) -> {
            int leftRank = riskRank(left);
            int rightRank = riskRank(right);
            if (leftRank != rightRank) {
                return Integer.compare(rightRank, leftRank);
            }
            return left.compareTo(right);
        });
        return copy;
    }

    private static int riskRank(String permission) {
        Permissions.Risk risk = Permissions.risk(permission);
        if (risk == null) {
            return 0;
        }
        switch (risk) {
            case CRITICAL: return 3;
            case HIGH: return 2;
            case MEDIUM: return 1;
            default: return 0;
        }
    }

}
