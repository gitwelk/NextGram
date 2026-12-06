package org.telegram.messenger;

import dev.nextgram.plugin.v1.host.MainNavigationStyle;

public final class MainNavigationAppearance {
    private static volatile MainNavigationStyle style = MainNavigationStyle.DEFAULT;
    private static String owner;

    private MainNavigationAppearance() {
    }

    public static MainNavigationStyle style() {
        return style;
    }

    public static synchronized void apply(String pluginId, MainNavigationStyle value) {
        owner = pluginId;
        update(value);
    }

    public static synchronized void reset(String pluginId) {
        if (pluginId.equals(owner)) {
            resetAll();
        }
    }

    public static synchronized void resetAll() {
        owner = null;
        update(MainNavigationStyle.DEFAULT);
    }

    private static void update(MainNavigationStyle value) {
        if (style != value) {
            style = value;
            NotificationCenter.getGlobalInstance().postNotificationNameOnUIThread(
                    NotificationCenter.mainNavigationAppearanceChanged);
        }
    }
}
