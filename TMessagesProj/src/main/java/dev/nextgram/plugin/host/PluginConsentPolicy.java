package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.nextgram.plugin.v1.Permissions;

public final class PluginConsentPolicy {

    private static final Set<String> EXPLICIT_CONFIRMATION;

    static {
        Set<String> permissions = new LinkedHashSet<>();
        permissions.add(Permissions.UI_SCREENS);
        permissions.add(Permissions.UI_OVERLAY);
        EXPLICIT_CONFIRMATION = Collections.unmodifiableSet(permissions);
    }

    private PluginConsentPolicy() {
    }

    public static boolean requiresExplicitConfirmation(String permission) {
        if (permission == null) {
            return false;
        }
        return Permissions.risk(permission) == Permissions.Risk.CRITICAL
                || EXPLICIT_CONFIRMATION.contains(permission);
    }

    public static List<String> explicitConfirmationRequired(List<String> requested, Set<String> alreadyGranted) {
        Set<String> granted = alreadyGranted != null ? alreadyGranted : Collections.emptySet();
        List<String> required = new ArrayList<>();
        for (String permission : requested) {
            if (requiresExplicitConfirmation(permission) && !granted.contains(permission)) {
                required.add(permission);
            }
        }
        return required;
    }

    public static List<String> newlyAddedCritical(PluginPermissionDiff diff) {
        if (diff == null) {
            return Collections.emptyList();
        }
        return explicitConfirmationRequired(diff.added(), Collections.emptySet());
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
