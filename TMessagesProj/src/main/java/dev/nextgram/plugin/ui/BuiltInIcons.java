package dev.nextgram.plugin.ui;

import org.telegram.messenger.R;

final class BuiltInIcons {

    static int resolve(String pluginId) {
        if ("app.nextgram.builtin.pluginmanager".equals(pluginId)) {
            return R.drawable.msg_settings_old;
        }
        if ("app.nextgram.builtin.community".equals(pluginId)) {
            return R.drawable.msg_share;
        }
        if ("app.nextgram.builtin.messageinfo".equals(pluginId)) {
            return R.drawable.msg_help;
        }
        return 0;
    }

    private BuiltInIcons() {
    }
}
