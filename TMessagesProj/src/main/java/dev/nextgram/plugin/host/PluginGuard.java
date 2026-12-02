package dev.nextgram.plugin.host;

import android.util.Log;

public final class PluginGuard {

    private PluginGuard() {
    }

    public static void call(String pluginId, String operation, Runnable action) {
        try {
            action.run();
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            report(pluginId, operation, error);
        }
    }

    public static <T> T callValue(String pluginId, String operation, ValueSupplier<T> action, T fallback) {
        try {
            return action.get();
        } catch (Throwable error) {
            if (error instanceof OutOfMemoryError) {
                throw (OutOfMemoryError) error;
            }
            report(pluginId, operation, error);
            return fallback;
        }
    }

    private static void report(String pluginId, String operation, Throwable error) {
        Log.e("ngp/" + pluginId, "Plugin failure during " + operation, error);
        PluginRuntime runtime = PluginRuntime.peek();
        if (runtime != null) {
            runtime.onPluginFailure(pluginId, operation, error);
        }
    }

    public interface ValueSupplier<T> {
        T get() throws Exception;
    }
}
