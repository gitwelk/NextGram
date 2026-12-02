package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.List;

import dev.nextgram.plugin.v1.OutgoingMessageContext;
import dev.nextgram.plugin.v1.OutgoingMessageInterceptor;
import dev.nextgram.plugin.v1.Registration;

public final class PluginInterceptorChain {

    private final List<Entry> interceptors = new ArrayList<>();

    public synchronized Registration add(String pluginId, OutgoingMessageInterceptor interceptor) {
        Entry entry = new Entry(pluginId, interceptor);
        interceptors.add(entry);
        return new Registration() {
            private volatile boolean open = true;

            @Override
            public void close() {
                synchronized (PluginInterceptorChain.this) {
                    if (open) {
                        open = false;
                        interceptors.remove(entry);
                    }
                }
            }

            @Override
            public boolean isActive() {
                return open;
            }

            @Override
            public String contributionId() {
                return pluginId;
            }
        };
    }

    public void run(OutgoingMessageContext context) {
        List<Entry> copy;
        synchronized (this) {
            copy = new ArrayList<>(interceptors);
        }
        for (Entry entry : copy) {
            PluginGuard.call(entry.pluginId, "outgoing interceptor", () ->
                    entry.interceptor.intercept(context));
            if (context.isCancelled()) {
                return;
            }
        }
    }

    public synchronized void removeAll(String pluginId) {
        interceptors.removeIf(entry -> entry.pluginId.equals(pluginId));
    }

    public synchronized boolean isEmpty() {
        return interceptors.isEmpty();
    }

    private static final class Entry {
        final String pluginId;
        final OutgoingMessageInterceptor interceptor;

        Entry(String pluginId, OutgoingMessageInterceptor interceptor) {
            this.pluginId = pluginId;
            this.interceptor = interceptor;
        }
    }
}
