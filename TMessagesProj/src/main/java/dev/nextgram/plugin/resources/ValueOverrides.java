package dev.nextgram.plugin.resources;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ValueOverrides<K, V> {

    private final Map<K, V> values = new LinkedHashMap<>();

    public synchronized void replace(Map<K, V> candidate, Map<K, V> fallback) {
        values.clear();
        if (candidate == null) {
            return;
        }
        for (Map.Entry<K, V> entry : candidate.entrySet()) {
            V value = entry.getValue();
            if (value == null && fallback != null) {
                value = fallback.get(entry.getKey());
            }
            if (value != null) {
                values.put(entry.getKey(), value);
            }
        }
    }

    public synchronized V active(K key) {
        return key != null ? values.get(key) : null;
    }

    public synchronized Map<K, V> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public synchronized boolean isEmpty() {
        return values.isEmpty();
    }

    public synchronized void clear() {
        values.clear();
    }
}
