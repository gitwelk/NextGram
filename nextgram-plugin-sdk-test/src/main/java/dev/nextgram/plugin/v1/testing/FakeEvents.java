/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.EventListener;
import dev.nextgram.plugin.v1.EventPriority;
import dev.nextgram.plugin.v1.Events;
import dev.nextgram.plugin.v1.Subscription;

public final class FakeEvents implements Events {

    private static final class Entry {
        final EventPriority priority;
        final EventListener<Event> listener;
        boolean active = true;

        Entry(EventPriority priority, EventListener<Event> listener) {
            this.priority = priority;
            this.listener = listener;
        }
    }

    private final Map<Class<?>, List<Entry>> listeners = new LinkedHashMap<>();

    @SuppressWarnings("unchecked")
    public void emit(Event event) {
        List<Entry> matching = new ArrayList<>();
        for (Map.Entry<Class<?>, List<Entry>> entry : listeners.entrySet()) {
            if (entry.getKey().isInstance(event)) {
                matching.addAll(entry.getValue());
            }
        }
        matching.sort(Comparator.comparingInt(item -> -item.priority.ordinal()));
        for (Entry entry : matching) {
            if (entry.active) {
                entry.listener.onEvent(event);
            }
        }
    }

    @Override
    public <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener) {
        return subscribe(type, EventPriority.NORMAL, listener);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> Subscription subscribe(Class<T> type, EventPriority priority, EventListener<T> listener) {
        Entry entry = new Entry(priority, (EventListener<Event>) listener);
        listeners.computeIfAbsent(type, ignored -> new ArrayList<>()).add(entry);
        return new Subscription() {
            @Override
            public void close() {
                entry.active = false;
                List<Entry> list = listeners.get(type);
                if (list != null) {
                    list.remove(entry);
                }
            }

            @Override
            public boolean isActive() {
                return entry.active;
            }
        };
    }
}
