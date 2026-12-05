package dev.nextgram.plugin.resources;

import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.LruCache;

import dev.nextgram.plugin.host.PluginRuntime;

public final class HostResourceResolver {

    private static final int ICON_CACHE_SIZE = 32;
    private static final LruCache<String, Drawable> ICON_CACHE = new LruCache<>(ICON_CACHE_SIZE);

    private HostResourceResolver() {
    }

    public static String string(String key, String fallback) {
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime == null) {
            return fallback;
        }
        String value = runtime.activeResourceString(key);
        return value != null ? value : fallback;
    }

    public static String iconPath(String key) {
        PluginRuntime runtime = PluginRuntime.peek();
        return runtime != null ? runtime.activeResourceIcon(key) : null;
    }

    public static Drawable icon(String key) {
        String path = iconPath(key);
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        synchronized (ICON_CACHE) {
            Drawable cached = ICON_CACHE.get(path);
            if (cached != null) {
                return cached;
            }
        }
        Drawable drawable = Drawable.createFromPath(path);
        if (drawable == null) {
            return null;
        }
        synchronized (ICON_CACHE) {
            ICON_CACHE.put(path, drawable);
        }
        return drawable;
    }

    public static CharSequence localized(CharSequence value) {
        if (value == null) {
            return null;
        }
        String key = value.toString();
        if (!key.startsWith("plugin.ui.")) {
            return value;
        }
        String override = string(key, null);
        return override != null ? override : value;
    }

    public static void clearIconCache() {
        synchronized (ICON_CACHE) {
            ICON_CACHE.evictAll();
        }
    }
}
