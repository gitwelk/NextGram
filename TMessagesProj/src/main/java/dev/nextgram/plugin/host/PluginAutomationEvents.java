package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.events.AutomationEvent;

public final class PluginAutomationEvents {

    public static final String STATUS_ADDED = "ADDED";
    public static final String STATUS_ENABLED = "ENABLED";
    public static final String STATUS_DISABLED = "DISABLED";
    public static final String STATUS_REMOVED = "REMOVED";
    public static final String STATUS_RUN_OK = "RUN_OK";
    public static final String STATUS_RUN_FAILED = "RUN_FAILED";

    private PluginAutomationEvents() {
    }

    public static void state(String pluginId, String ruleId, String status, String errorCode) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (pluginId == null || runtime == null || !PluginEventGate.allowGlobal()) {
            return;
        }
        runtime.eventBus().publishTo(pluginId, new AutomationEvent(
                ruleId, status, errorCode, System.currentTimeMillis()));
    }
}
