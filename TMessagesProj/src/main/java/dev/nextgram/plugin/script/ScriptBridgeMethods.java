package dev.nextgram.plugin.script;

import java.util.Set;

final class ScriptBridgeMethods {

    private static final Set<String> EXACT = Set.of(
            "debug.trace",
            "log",
            "settings.add",
            "screens.replace",
            "screens.addSlot",
            "screens.remove",
            "screens.removeSlot",
            "ui.invalidate",
            "ui.page",
            "interceptors.outgoing",
            "interceptors.notification",
            "http.request",
            "resources.apply",
            "resources.reset",
            "resources.isActive",
            "resources.state",
            "native.call"
    );

    private static final String[] PREFIXES = {
            "storage.",
            "overlays.",
            "navigation.",
            "scheduler.",
            "contributions.",
            "events.",
            "automation.",
            "messages.",
            "chats.",
            "chatAdmin.",
            "media.",
            "notifications.",
            "appearance."
    };

    private ScriptBridgeMethods() {
    }

    static boolean isKnown(String method) {
        if (method == null || method.isEmpty()) {
            return false;
        }
        if (EXACT.contains(method)) {
            return true;
        }
        for (String prefix : PREFIXES) {
            if (method.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
