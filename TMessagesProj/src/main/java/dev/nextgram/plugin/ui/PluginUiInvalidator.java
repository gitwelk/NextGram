package dev.nextgram.plugin.ui;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class PluginUiInvalidator {

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Object LOCK = new Object();
    private static final Map<String, Set<Runnable>> SURFACES = new HashMap<>();
    private static final Set<String> SCHEDULED = new HashSet<>();

    private PluginUiInvalidator() {
    }

    public static void register(String pluginId, Runnable surface) {
        if (pluginId == null || surface == null) {
            return;
        }
        synchronized (LOCK) {
            Set<Runnable> surfaces = SURFACES.get(pluginId);
            if (surfaces == null) {
                surfaces = Collections.newSetFromMap(new WeakHashMap<>());
                SURFACES.put(pluginId, surfaces);
            }
            surfaces.add(surface);
        }
    }

    public static void unregister(String pluginId, Runnable surface) {
        if (pluginId == null || surface == null) {
            return;
        }
        synchronized (LOCK) {
            Set<Runnable> surfaces = SURFACES.get(pluginId);
            if (surfaces == null) {
                return;
            }
            surfaces.remove(surface);
            if (surfaces.isEmpty()) {
                SURFACES.remove(pluginId);
            }
        }
    }

    public static void invalidate(String pluginId) {
        if (pluginId == null) {
            return;
        }
        synchronized (LOCK) {
            if (!SURFACES.containsKey(pluginId) || !SCHEDULED.add(pluginId)) {
                return;
            }
        }
        if (!MAIN.post(() -> flush(pluginId))) {
            synchronized (LOCK) {
                SCHEDULED.remove(pluginId);
            }
            Log.w("ngp/render", "Main thread rejected a plugin invalidate callback");
        }
    }

    private static void flush(String pluginId) {
        List<Runnable> surfaces = new ArrayList<>();
        synchronized (LOCK) {
            SCHEDULED.remove(pluginId);
            Set<Runnable> registered = SURFACES.get(pluginId);
            if (registered != null) {
                surfaces.addAll(registered);
                if (registered.isEmpty()) {
                    SURFACES.remove(pluginId);
                }
            }
        }
        for (Runnable surface : surfaces) {
            try {
                surface.run();
            } catch (RuntimeException ignored) {
            }
        }
    }
}
