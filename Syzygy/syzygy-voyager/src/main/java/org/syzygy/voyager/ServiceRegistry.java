/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.syzygy.voyager;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thread-safe service registry tracking service ownership by plugin.
 */
public final class ServiceRegistry {

    private static final class Entry {
        final String ownerPluginId;
        final Object impl;

        Entry(String ownerPluginId, Object impl) {
            this.ownerPluginId = ownerPluginId;
            this.impl = impl;
        }
    }

    private final Object lock = new Object();
    private final Map<Class<?>, Entry> byType = new LinkedHashMap<>();
    private final Map<String, Map<Class<?>, Object>> byOwner = new LinkedHashMap<>();

    public <T> void register(String pluginId, Class<T> type, T impl) {
        Objects.requireNonNull(pluginId, "pluginId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(impl, "impl");
        if (!type.isInstance(impl)) {
            throw new IllegalArgumentException("Service implementation does not implement " + type.getName());
        }
        synchronized (lock) {
            Entry existing = byType.get(type);
            if (existing != null && !existing.ownerPluginId.equals(pluginId)) {
                throw new VoyagerException("Service already registered for type " + type.getName()
                        + " by plugin '" + existing.ownerPluginId + "'");
            }
            byType.put(type, new Entry(pluginId, impl));
            byOwner.computeIfAbsent(pluginId, k -> new IdentityHashMap<>()).put(type, impl);
        }
    }

    public <T> T get(Class<T> type) {
        Objects.requireNonNull(type, "type");
        synchronized (lock) {
            Entry entry = byType.get(type);
            if (entry == null) {
                return null;
            }
            return type.cast(entry.impl);
        }
    }

    public void unregisterAll(String pluginId) {
        Objects.requireNonNull(pluginId, "pluginId");
        synchronized (lock) {
            Map<Class<?>, Object> owned = byOwner.remove(pluginId);
            if (owned == null) {
                return;
            }
            for (Class<?> type : owned.keySet()) {
                Entry entry = byType.get(type);
                if (entry != null && pluginId.equals(entry.ownerPluginId)) {
                    byType.remove(type);
                }
            }
        }
    }
}
