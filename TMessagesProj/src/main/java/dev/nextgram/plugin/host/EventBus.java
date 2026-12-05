package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicLong;

import dev.nextgram.plugin.v1.Event;
import dev.nextgram.plugin.v1.EventListener;
import dev.nextgram.plugin.v1.EventPriority;
import dev.nextgram.plugin.v1.Subscription;

public final class EventBus {

    private final Map<String, CopyOnWriteArrayList<SubscriptionImpl<?>>> subscriptions = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public synchronized <T extends Event> Subscription subscribe(
            String pluginId,
            Class<T> type,
            EventPriority priority,
            EventListener<T> listener,
            PluginSchedulerImpl scheduler
    ) {
        return subscribe(pluginId, type, priority, listener, scheduler::runOnBackground);
    }

    synchronized <T extends Event> Subscription subscribe(
            String pluginId,
            Class<T> type,
            EventPriority priority,
            EventListener<T> listener,
            Executor executor
    ) {
        SubscriptionImpl<T> subscription = new SubscriptionImpl<>(
                pluginId, type, priority != null ? priority : EventPriority.NORMAL,
                sequence.incrementAndGet(), listener, executor
        );
        subscriptions.computeIfAbsent(pluginId, key -> new CopyOnWriteArrayList<>()).add(subscription);
        return subscription;
    }

    public void publish(Event event) {
        if (event == null || subscriptions.isEmpty()) {
            return;
        }
        List<SubscriptionImpl<?>> targets = new ArrayList<>();
        for (CopyOnWriteArrayList<SubscriptionImpl<?>> list : subscriptions.values()) {
            for (SubscriptionImpl<?> subscription : list) {
                if (subscription.active && subscription.type.isInstance(event)) {
                    targets.add(subscription);
                }
            }
        }
        deliver(targets, event);
    }

    public void publishTo(String pluginId, Event event) {
        if (pluginId == null || event == null) {
            return;
        }
        CopyOnWriteArrayList<SubscriptionImpl<?>> list = subscriptions.get(pluginId);
        if (list == null) {
            return;
        }
        List<SubscriptionImpl<?>> targets = new ArrayList<>();
        for (SubscriptionImpl<?> subscription : list) {
            if (subscription.active && subscription.type.isInstance(event)) {
                targets.add(subscription);
            }
        }
        deliver(targets, event);
    }

    private void deliver(List<SubscriptionImpl<?>> targets, Event event) {
        targets.sort(Comparator
                .comparingInt((SubscriptionImpl<?> subscription) -> subscription.priority.ordinal())
                .thenComparingLong(subscription -> subscription.order));
        for (SubscriptionImpl<?> subscription : targets) {
            if (subscription.active) {
                subscription.deliver(event);
            }
        }
    }

    public synchronized void removeAll(String pluginId) {
        CopyOnWriteArrayList<SubscriptionImpl<?>> list = subscriptions.remove(pluginId);
        if (list != null) {
            for (SubscriptionImpl<?> subscription : list) {
                subscription.active = false;
            }
            list.clear();
        }
    }

    public synchronized boolean hasSubscribers(String pluginId) {
        CopyOnWriteArrayList<SubscriptionImpl<?>> list = subscriptions.get(pluginId);
        return list != null && !list.isEmpty();
    }

    private static final class SubscriptionImpl<T extends Event> implements Subscription {
        private final String pluginId;
        private final Class<T> type;
        private final EventPriority priority;
        private final long order;
        private final EventListener<T> listener;
        private final Executor executor;
        private volatile boolean active = true;

        SubscriptionImpl(
                String pluginId,
                Class<T> type,
                EventPriority priority,
                long order,
                EventListener<T> listener,
                Executor executor
        ) {
            this.pluginId = pluginId;
            this.type = type;
            this.priority = priority;
            this.order = order;
            this.listener = listener;
            this.executor = executor;
        }

        @SuppressWarnings("unchecked")
        void deliver(Event event) {
            executor.execute(() -> {
                if (!active) {
                    return;
                }
                PluginGuard.call(pluginId, "event " + type.getSimpleName(), () -> {
                    try {
                        listener.onEvent((T) event);
                    } catch (ClassCastException ignored) {
                    }
                });
            });
        }

        @Override
        public void close() {
            active = false;
        }

        @Override
        public boolean isActive() {
            return active;
        }
    }
}
