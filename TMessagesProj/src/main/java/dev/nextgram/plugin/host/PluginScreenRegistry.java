package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.android.PluginScreenFactory;
import dev.nextgram.plugin.v1.android.ScreenKey;

public final class PluginScreenRegistry {

    public static final class Provider {
        private final String pluginId;
        private final PluginScreenFactory factory;

        private Provider(String pluginId, PluginScreenFactory factory) {
            this.pluginId = pluginId;
            this.factory = factory;
        }

        public String pluginId() {
            return pluginId;
        }

        public PluginScreenFactory factory() {
            return factory;
        }
    }

    private final Map<ScreenKey, List<Provider>> stacks = new HashMap<>();
    private Runnable listener;

    public void register(String pluginId, ScreenKey key, PluginScreenFactory factory) {
        if (pluginId == null || pluginId.isEmpty()) {
            throw new IllegalArgumentException("Plugin id is required");
        }
        if (key == null) {
            throw new IllegalArgumentException("Screen key is required");
        }
        if (factory == null) {
            throw new IllegalArgumentException("Screen factory is required");
        }
        synchronized (this) {
            List<Provider> stack = stacks.get(key);
            if (stack == null) {
                stack = new ArrayList<>();
                stacks.put(key, stack);
            } else {
                for (Provider provider : stack) {
                    if (provider.pluginId.equals(pluginId)) {
                        throw new IllegalArgumentException(
                                "Plugin " + pluginId + " already replaces " + key.id());
                    }
                }
            }
            stack.add(new Provider(pluginId, factory));
        }
        notifyChanged();
    }

    public boolean remove(String pluginId, ScreenKey key) {
        boolean removed = false;
        synchronized (this) {
            List<Provider> stack = stacks.get(key);
            if (stack != null) {
                for (Iterator<Provider> iterator = stack.iterator(); iterator.hasNext(); ) {
                    if (iterator.next().pluginId.equals(pluginId)) {
                        iterator.remove();
                        removed = true;
                        break;
                    }
                }
                if (stack.isEmpty()) {
                    stacks.remove(key);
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
            for (Iterator<List<Provider>> iterator = stacks.values().iterator();
                 iterator.hasNext(); ) {
                List<Provider> stack = iterator.next();
                for (Iterator<Provider> providerIterator = stack.iterator();
                     providerIterator.hasNext(); ) {
                    if (providerIterator.next().pluginId.equals(pluginId)) {
                        providerIterator.remove();
                        removed = true;
                    }
                }
                if (stack.isEmpty()) {
                    iterator.remove();
                }
            }
        }
        if (removed) {
            notifyChanged();
        }
        return removed;
    }

    public Provider provider(ScreenKey key) {
        synchronized (this) {
            List<Provider> stack = stacks.get(key);
            return stack == null || stack.isEmpty() ? null : stack.get(stack.size() - 1);
        }
    }

    public List<Provider> providers(ScreenKey key) {
        synchronized (this) {
            List<Provider> stack = stacks.get(key);
            return stack == null
                    ? Collections.emptyList()
                    : Collections.unmodifiableList(new ArrayList<>(stack));
        }
    }

    public boolean hasAny() {
        synchronized (this) {
            for (List<Provider> stack : stacks.values()) {
                if (!stack.isEmpty()) {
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
