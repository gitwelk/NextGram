package dev.nextgram.plugin.host;

public final class PluginNotificationInterceptors {

    private PluginNotificationInterceptors() {
    }

    public static NotificationInterceptorChain.Result intercept(
            int account,
            long dialogId,
            String title,
            String text,
            String channelId
    ) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return new NotificationInterceptorChain.Result(title, text, channelId, false);
        }
        return runtime.notificationInterceptors().run(account, dialogId, title, text, channelId);
    }
}
