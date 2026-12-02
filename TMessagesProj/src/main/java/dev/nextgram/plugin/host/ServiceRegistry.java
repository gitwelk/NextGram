package dev.nextgram.plugin.host;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ServiceKey;
import dev.nextgram.plugin.v1.Services;

public final class ServiceRegistry implements Services {

    private static final class Provider<T> {
        final String pluginId;
        final T instance;

        Provider(String pluginId, T instance) {
            this.pluginId = pluginId;
            this.instance = instance;
        }
    }

    private final Map<String, List<Provider<?>>> providers = new LinkedHashMap<>();
    private final Map<String, String> active = new LinkedHashMap<>();

    @Override
    public synchronized <T> Registration register(ServiceKey<T> key, T provider) {
        return register("external", key, provider);
    }

    public synchronized <T> Registration register(String pluginId, ServiceKey<T> key, T provider) {
        if (provider == null) {
            throw new IllegalArgumentException("Service provider is null");
        }
        Provider<T> entry = new Provider<>(pluginId, provider);
        providers.computeIfAbsent(key.id(), ignored -> new ArrayList<>()).add(entry);
        return new Registration() {
            private volatile boolean open = true;

            @Override
            public void close() {
                synchronized (ServiceRegistry.this) {
                    if (open) {
                        open = false;
                        List<Provider<?>> list = providers.get(key.id());
                        if (list != null) {
                            list.remove(entry);
                        }
                    }
                }
            }

            @Override
            public boolean isActive() {
                return open;
            }

            @Override
            public String contributionId() {
                return key.id();
            }
        };
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized <T> T get(ServiceKey<T> key) {
        List<Provider<?>> list = providers.get(key.id());
        if (list == null || list.isEmpty()) {
            return null;
        }
        String selected = active.get(key.id());
        if (selected != null) {
            for (Provider<?> provider : list) {
                if (selected.equals(provider.pluginId)) {
                    return (T) provider.instance;
                }
            }
        }
        return (T) list.get(0).instance;
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized <T> List<T> all(ServiceKey<T> key) {
        List<Provider<?>> list = providers.get(key.id());
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<T> result = new ArrayList<>(list.size());
        for (Provider<?> provider : list) {
            result.add((T) provider.instance);
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public synchronized <T> void select(ServiceKey<T> key, String providerId) {
        active.put(key.id(), providerId);
    }

    public synchronized void removeAll(String pluginId) {
        for (List<Provider<?>> list : providers.values()) {
            list.removeIf(provider -> provider.pluginId.equals(pluginId));
        }
        providers.values().removeIf(List::isEmpty);
    }
}
