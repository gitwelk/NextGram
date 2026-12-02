package dev.nextgram.plugin.host;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import dev.nextgram.plugin.v1.PluginPreferences;

public final class PluginPreferencesImpl implements PluginPreferences {

    private final SharedPreferences preferences;

    public PluginPreferencesImpl(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    @Override
    public boolean getBoolean(String key, boolean fallback) {
        return preferences.getBoolean(key, fallback);
    }

    @Override
    public int getInt(String key, int fallback) {
        return preferences.getInt(key, fallback);
    }

    @Override
    public long getLong(String key, long fallback) {
        return preferences.getLong(key, fallback);
    }

    @Override
    public String getString(String key, String fallback) {
        return preferences.getString(key, fallback);
    }

    @Override
    public Set<String> getStringSet(String key, Set<String> fallback) {
        Set<String> value = preferences.getStringSet(key, fallback);
        return value != null ? value : fallback;
    }

    @Override
    public void put(String key, Object value) {
        SharedPreferences.Editor editor = preferences.edit();
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        } else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else if (value instanceof Set) {
            @SuppressWarnings("unchecked")
            Set<String> strings = (Set<String>) value;
            editor.putStringSet(key, strings);
        } else if (value == null) {
            editor.remove(key);
        } else {
            editor.putString(key, String.valueOf(value));
        }
        editor.apply();
    }

    @Override
    public void remove(String key) {
        preferences.edit().remove(key).apply();
    }

    @Override
    public void clear() {
        preferences.edit().clear().apply();
    }

    @SuppressWarnings("unchecked")
    @Override
    public Map<String, ?> getAll() {
        Map<String, ?> all = preferences.getAll();
        return Collections.unmodifiableMap(all);
    }

    @Override
    public void apply() {
        preferences.edit().apply();
    }

    @Override
    public void commit() {
        preferences.edit().commit();
    }
}
