package dev.nextgram.plugin.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.DrawableRes;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

import java.io.File;
import java.io.IOException;

import dev.nextgram.plugin.host.InstalledPlugin;
import dev.nextgram.plugin.v1.ui.IconRef;

public final class PluginIcons {

    private PluginIcons() {
    }

    public static Drawable settingsIcon(Context context, InstalledPlugin plugin, IconRef icon) {
        if (icon == null) {
            return null;
        }
        if (!icon.isAsset()) {
            String name = icon.hostName();
            if (name == null || !name.matches("[a-z][a-z0-9_]*")) {
                return null;
            }
            String resourcePackage = context.getResources().getResourcePackageName(R.drawable.msg_info);
            int id = context.getResources().getIdentifier(name, "drawable", resourcePackage);
            return context.getDrawable(id != 0 ? id : resolve(icon));
        }
        return resolveAsset(context, plugin, icon.assetPath(), 24);
    }

    public static Drawable resolveAsset(Context context, InstalledPlugin plugin, String path, int maxSizeDp) {
        if (plugin == null || plugin.payloadPath() == null || path == null || !path.startsWith("assets/")) {
            return null;
        }
        try {
            File payload = new File(plugin.payloadPath()).getCanonicalFile();
            File file = new File(payload, path).getCanonicalFile();
            if (!file.getPath().startsWith(new File(payload, "assets").getPath() + File.separator)
                    || !file.isFile()) {
                return null;
            }
            Bitmap bitmap = PluginAvatarView.decode(file.getPath());
            if (bitmap == null) {
                return null;
            }
            if (maxSizeDp > 0) {
                float scale = (float) AndroidUtilities.dp(maxSizeDp) / Math.max(bitmap.getWidth(), bitmap.getHeight());
                bitmap = Bitmap.createScaledBitmap(
                        bitmap,
                        Math.max(1, Math.round(bitmap.getWidth() * scale)),
                        Math.max(1, Math.round(bitmap.getHeight() * scale)),
                        true
                );
            }
            bitmap.setDensity(context.getResources().getDisplayMetrics().densityDpi);
            return new BitmapDrawable(context.getResources(), bitmap);
        } catch (IOException ignored) {
            return null;
        }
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
            case "msg_forward":
                return R.drawable.msg_forward;
            case "msg_gallery":
                return R.drawable.msg_gallery;
            case "msg_download":
                return R.drawable.msg_download;
            case "msg_copy":
                return R.drawable.msg_copy;
            case "msg_help":
            case "msg_question":
                return R.drawable.msg_help;
            case "next_plugin_manager":
                return R.drawable.next_plugin_manager;
            case "next_updates":
                return R.drawable.next_updates;
            case "next_ws_proxy":
                return R.drawable.next_ws_proxy;
            case "msg_translate":
                return R.drawable.msg_translate;
            case "msg_premium_translate":
                return R.drawable.msg_premium_translate;
            case "msg_palette":
                return R.drawable.msg_palette;
            case "msg_info":
            default:
                return R.drawable.msg_info;
        }
    }
}
