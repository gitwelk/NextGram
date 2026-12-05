package dev.nextgram.plugin.host;

import dev.nextgram.plugin.v1.events.NotificationEvent;

public final class PluginNotificationEvents {

    private PluginNotificationEvents() {
    }

    public static void posted(int account, long dialogId, String title, String text) {
        if (!PluginEventGate.allowDialog(account, dialogId)) {
            return;
        }
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return;
        }
        runtime.publish(new NotificationEvent(
                account, dialogId, title, text, System.currentTimeMillis()));
    }
}
