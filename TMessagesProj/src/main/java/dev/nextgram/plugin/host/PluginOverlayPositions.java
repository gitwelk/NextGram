package dev.nextgram.plugin.host;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Persists the dragged top-left corner of an overlay in density-independent pixels, so
 * the position survives rotation, density changes and process restarts.
 */
final class PluginOverlayPositions {

    private static final String PREFS = "nextgram_plugin_overlay_positions";
    private static final String SEPARATOR = ",";

    private final SharedPreferences preferences;

    PluginOverlayPositions(Context context) {
        this.preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    float[] read(String pluginId, String overlayId) {
        String value = preferences.getString(key(pluginId, overlayId), null);
        if (value == null) {
            return null;
        }
        int separator = value.indexOf(SEPARATOR);
        if (separator <= 0) {
            return null;
        }
        try {
            float x = Float.parseFloat(value.substring(0, separator));
            float y = Float.parseFloat(value.substring(separator + 1));
            if (!Float.isFinite(x) || !Float.isFinite(y)) {
                return null;
            }
            return new float[]{x, y};
        } catch (NumberFormatException error) {
            return null;
        }
    }

    void write(String pluginId, String overlayId, float xDp, float yDp) {
        preferences.edit()
                .putString(key(pluginId, overlayId), xDp + SEPARATOR + yDp)
                .apply();
    }

    void remove(String pluginId, String overlayId) {
        preferences.edit().remove(key(pluginId, overlayId)).apply();
    }

    private static String key(String pluginId, String overlayId) {
        return pluginId + '/' + overlayId;
    }
}
