package dev.nextgram.plugin.v1;

public interface Events {

    <T extends Event> Subscription subscribe(Class<T> type, EventListener<T> listener);

    <T extends Event> Subscription subscribe(Class<T> type, EventPriority priority, EventListener<T> listener);
}
