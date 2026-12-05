package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import dev.nextgram.plugin.v1.android.DeclarativeOverlay;
import dev.nextgram.plugin.v1.android.OverlayHost;
import dev.nextgram.plugin.v1.android.OverlaySpec;

public final class PluginOverlayRegistry {

    public static final int MAX_TOTAL_OVERLAYS = 12;

    private static final Pattern OVERLAY_ID = Pattern.compile(
            "[A-Za-z0-9][A-Za-z0-9._-]{0,63}");

    public static final class Entry {
        private final String pluginId;
        private final OverlaySpec spec;
        private final DeclarativeOverlay overlay;
        private final long sequence;

        private Entry(String pluginId, OverlaySpec spec, DeclarativeOverlay overlay, long sequence) {
            this.pluginId = pluginId;
            this.spec = spec;
            this.overlay = overlay;
            this.sequence = sequence;
        }

        public String pluginId() {
            return pluginId;
        }

        public OverlaySpec spec() {
            return spec;
        }

        public DeclarativeOverlay overlay() {
            return overlay;
        }

        long sequence() {
            return sequence;
        }
    }

    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private long nextSequence;
    private Runnable listener;

    public Entry add(String pluginId, OverlaySpec spec, DeclarativeOverlay overlay) {
        if (pluginId == null || pluginId.isEmpty()) {
            throw new IllegalArgumentException("Plugin id is required");
        }
        if (spec == null) {
            throw new IllegalArgumentException("Overlay spec is required");
        }
        if (overlay == null) {
            throw new IllegalArgumentException("Overlay content is required");
        }
        String overlayId = validOverlayId(spec.id());
        Entry added;
        synchronized (this) {
            String key = key(pluginId, overlayId);
            if (entries.containsKey(key)) {
                throw new IllegalArgumentException(
                        "Plugin " + pluginId + " already shows overlay " + overlayId);
            }
            int pluginCount = countLocked(pluginId);
            if (pluginCount >= OverlayHost.MAX_OVERLAYS_PER_PLUGIN) {
                throw new IllegalArgumentException(
                        "A plugin may show at most " + OverlayHost.MAX_OVERLAYS_PER_PLUGIN
                                + " overlays");
            }
            if (entries.size() >= MAX_TOTAL_OVERLAYS) {
                throw new IllegalArgumentException("Too many overlays are visible");
            }
            added = new Entry(pluginId, spec, overlay, nextSequence++);
            entries.put(key, added);
        }
        notifyChanged();
        return added;
    }

    public boolean remove(String pluginId, String overlayId) {
        boolean removed;
        synchronized (this) {
            removed = entries.remove(key(pluginId, overlayId)) != null;
        }
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public boolean removeAll(String pluginId) {
        if (pluginId == null) {
            return false;
        }
        boolean removed = false;
        synchronized (this) {
            Iterator<Map.Entry<String, Entry>> iterator = entries.entrySet().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getValue().pluginId.equals(pluginId)) {
                    iterator.remove();
                    removed = true;
                }
            }
        }
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public boolean removeIfMissingPermission(Predicate<String> granted) {
        boolean removed = false;
        synchronized (this) {
            Iterator<Map.Entry<String, Entry>> iterator = entries.entrySet().iterator();
            while (iterator.hasNext()) {
                Entry entry = iterator.next().getValue();
                if (!granted.test(entry.pluginId)) {
                    iterator.remove();
                    removed = true;
                }
            }
        }
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public Entry entry(String pluginId, String overlayId) {
        synchronized (this) {
            return entries.get(key(pluginId, overlayId));
        }
    }

    public List<Entry> entries() {
        synchronized (this) {
            List<Entry> snapshot = new ArrayList<>(entries.values());
            snapshot.sort((left, right) -> Long.compare(left.sequence, right.sequence));
            return Collections.unmodifiableList(snapshot);
        }
    }

    public int count(String pluginId) {
        synchronized (this) {
            return countLocked(pluginId);
        }
    }

    public int size() {
        synchronized (this) {
            return entries.size();
        }
    }

    public boolean hasAny() {
        synchronized (this) {
            return !entries.isEmpty();
        }
    }

    public void setListener(Runnable listener) {
        synchronized (this) {
            this.listener = listener;
        }
    }

    private int countLocked(String pluginId) {
        int count = 0;
        for (Entry entry : entries.values()) {
            if (entry.pluginId.equals(pluginId)) {
                count++;
            }
        }
        return count;
    }

    private static String key(String pluginId, String overlayId) {
        String plugin = pluginId != null ? pluginId : "";
        String overlay = overlayId != null ? overlayId : "";
        return plugin.length() + ":" + plugin + '/' + overlay;
    }

    private static String validOverlayId(String overlayId) {
        if (overlayId == null || !OVERLAY_ID.matcher(overlayId).matches()) {
            throw new IllegalArgumentException(
                    "Overlay id must match [A-Za-z0-9][A-Za-z0-9._-]{0,63}");
        }
        return overlayId;
    }

    private void notifyChanged() {
        Runnable current;
        synchronized (this) {
            current = listener;
        }
        if (current != null) {
            current.run();
        }
    }
}
