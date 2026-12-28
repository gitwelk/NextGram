package dev.nextgram.plugin.ui;

import org.telegram.messenger.R;

final class BuiltInIcons {

    static int resolve(String pluginId) {
        if ("app.nextgram.builtin.pluginmanager".equals(pluginId)) {
            return R.drawable.next_plugin_manager;
        }
        if ("app.nextgram.builtin.updates".equals(pluginId)) {
            return R.drawable.next_updates;
        }
        if ("app.nextgram.builtin.community".equals(pluginId)) {
            return R.drawable.msg_share;
        }
        if ("app.nextgram.builtin.messageinfo".equals(pluginId)) {
            return R.drawable.msg_help;
        }
        if ("app.nextgram.builtin.nextwsproxy".equals(pluginId)) {
            return R.drawable.next_ws_proxy;
        }
        return 0;
    }

    private BuiltInIcons() {
    }
}
