package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.android.SlotContribution;
import dev.nextgram.plugin.v1.android.SlotKey;
import dev.nextgram.plugin.v1.android.SlotSpec;

public final class PluginSlotRegistry {

    public static final class Entry {
        private final String pluginId;
        private final SlotContribution contribution;
        private final int order;
        private final long sequence;

        private Entry(String pluginId, SlotContribution contribution, int order, long sequence) {
            this.pluginId = pluginId;
            this.contribution = contribution;
            this.order = order;
            this.sequence = sequence;
        }

        public String pluginId() {
            return pluginId;
        }

        public SlotContribution contribution() {
            return contribution;
        }
    }

    private static final Comparator<Entry> ORDER = (left, right) -> {
        int byOrder = Integer.compare(left.order, right.order);
        return byOrder != 0 ? byOrder : Long.compare(left.sequence, right.sequence);
    };

    private final Map<SlotKey, List<Entry>> contributions = new HashMap<>();
    private long nextSequence;
    private Runnable listener;

    public void add(String pluginId, SlotKey key, SlotContribution contribution) {
        if (pluginId == null || pluginId.isEmpty()) {
            throw new IllegalArgumentException("Plugin id is required");
        }
        if (key == null) {
            throw new IllegalArgumentException("Slot key is required");
        }
        if (contribution == null) {
            throw new IllegalArgumentException("Slot contribution is required");
        }
        String contributionId = contribution.id();
        if (contributionId == null || contributionId.isEmpty()) {
            throw new IllegalArgumentException("Slot contribution id is required");
        }
        SlotSpec spec = contribution.spec();
        int order = spec != null ? spec.order() : 0;
        synchronized (this) {
            List<Entry> entries = contributions.get(key);
            if (entries == null) {
                entries = new ArrayList<>();
                contributions.put(key, entries);
            } else {
                for (Entry entry : entries) {
                    if (entry.pluginId.equals(pluginId)
                            && entry.contribution.id().equals(contributionId)) {
                        throw new IllegalArgumentException(
                                "Plugin " + pluginId + " already contributes " + contributionId);
                    }
                }
            }
            entries.add(new Entry(pluginId, contribution, order, nextSequence++));
            entries.sort(ORDER);
        }
        notifyChanged();
    }

    public boolean remove(String pluginId, SlotKey key, String contributionId) {
        boolean removed = false;
        synchronized (this) {
            List<Entry> entries = contributions.get(key);
            if (entries != null) {
                for (Iterator<Entry> iterator = entries.iterator(); iterator.hasNext(); ) {
                    Entry entry = iterator.next();
                    if (entry.pluginId.equals(pluginId)
                            && entry.contribution.id().equals(contributionId)) {
                        iterator.remove();
                        removed = true;
                        break;
                    }
                }
                if (entries.isEmpty()) {
                    contributions.remove(key);
                }
            }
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
            for (Iterator<List<Entry>> iterator = contributions.values().iterator();
                 iterator.hasNext(); ) {
                List<Entry> entries = iterator.next();
                for (Iterator<Entry> entryIterator = entries.iterator();
                     entryIterator.hasNext(); ) {
                    if (entryIterator.next().pluginId.equals(pluginId)) {
                        entryIterator.remove();
                        removed = true;
                    }
                }
                if (entries.isEmpty()) {
                    iterator.remove();
                }
            }
        }
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public List<Entry> contributions(SlotKey key) {
        synchronized (this) {
            List<Entry> entries = contributions.get(key);
            return entries == null
                    ? Collections.emptyList()
                    : Collections.unmodifiableList(new ArrayList<>(entries));
        }
    }

    public boolean hasAny() {
        synchronized (this) {
            for (List<Entry> entries : contributions.values()) {
                if (!entries.isEmpty()) {
                    return true;
                }
            }
            return false;
        }
    }

    public void setListener(Runnable listener) {
        synchronized (this) {
            this.listener = listener;
        }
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
