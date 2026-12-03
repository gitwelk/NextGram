package dev.nextgram.plugin.ui;

import androidx.annotation.DrawableRes;

import org.telegram.messenger.R;

import dev.nextgram.plugin.v1.ui.IconRef;

public final class PluginIcons {

    private PluginIcons() {
    }

    @DrawableRes
    public static int resolve(IconRef icon) {
        if (icon == null || icon.isAsset() || icon.hostName() == null) {
            return R.drawable.msg_info;
        }
        switch (icon.hostName()) {
            case "settings":
            case "msg_settings":
                return R.drawable.msg_settings_old;
            case "msg_delete":
                return R.drawable.msg_delete;
            case "msg_add":
                return R.drawable.msg_add;
            case "stats":
            case "msg_stats":
                return R.drawable.msg_stats;
            case "msg_share":
                return R.drawable.msg_share;
            case "msg_help":
            case "msg_question":
                return R.drawable.msg_help;
            case "msg_translate":
                return R.drawable.msg_translate;
            case "msg_premium_translate":
                return R.drawable.msg_premium_translate;
            case "msg_info":
            default:
                return R.drawable.msg_info;
        }
    }
}
