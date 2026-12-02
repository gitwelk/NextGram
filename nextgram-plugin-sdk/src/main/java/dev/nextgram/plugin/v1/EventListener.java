package dev.nextgram.plugin.v1;

public interface EventListener<T extends Event> {

    void onEvent(T event);
}
