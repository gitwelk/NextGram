/*
 * NextGram Plugin SDK.
 * SPDX-License-Identifier: GPL-2.0-or-later
 * See LICENSE and LICENSE-EXCEPTION in the repository root.
 */

package dev.nextgram.plugin.v1.testing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.nextgram.plugin.v1.Registration;
import dev.nextgram.plugin.v1.ServiceKey;
import dev.nextgram.plugin.v1.Services;

public final class FakeServices implements Services {

    private final Map<ServiceKey<?>, List<Object>> services = new LinkedHashMap<>();

    @Override
    public <T> Registration register(ServiceKey<T> key, T provider) {
        List<Object> list = services.computeIfAbsent(key, ignored -> new ArrayList<>());
        list.add(provider);
        return new Registration() {
            private boolean active = true;

            @Override
            public void close() {
                active = false;
                list.remove(provider);
            }

            @Override
            public boolean isActive() {
                return active;
            }

            @Override
            public String contributionId() {
                return key.id();
            }
        };
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(ServiceKey<T> key) {
        List<Object> list = services.get(key);
        return list == null || list.isEmpty() ? null : (T) list.get(0);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> List<T> all(ServiceKey<T> key) {
        List<Object> list = services.get(key);
        return list == null ? Collections.emptyList() : Collections.unmodifiableList((List<T>) new ArrayList<>(list));
    }

    @Override
    public <T> void select(ServiceKey<T> key, String providerId) {
    }
}
