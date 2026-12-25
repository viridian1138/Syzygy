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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory registry of discovered plugins.
 */
public final class PluginRegistry {

    private final Map<String, DiscoveredPlugin> byId = new LinkedHashMap<>();

    void add(DiscoveredPlugin plugin) {
        byId.put(plugin.descriptor().id(), plugin);
    }

    public DiscoveredPlugin getById(String id) {
        return byId.get(id);
    }

    /**
     * Returns all discovered plugins in stable order by id.
     */
    public List<DiscoveredPlugin> listAll() {
        List<DiscoveredPlugin> list = new ArrayList<>(byId.values());
        list.sort((a, b) -> a.descriptor().id().compareTo(b.descriptor().id()));
        return Collections.unmodifiableList(list);
    }

    public int size() {
        return byId.size();
    }

    boolean contains(String id) {
        return byId.containsKey(id);
    }
}
