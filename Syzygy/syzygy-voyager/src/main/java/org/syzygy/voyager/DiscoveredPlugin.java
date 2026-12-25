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

import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Objects;

import org.syzygy.core.plugin.PluginDescriptor;

/**
 * A discovered plugin and its prepared (not started) classloader.
 */
public final class DiscoveredPlugin {

    private final PluginDescriptor descriptor;
    private final Path location;
    private final URLClassLoader classLoader;
    private volatile PluginState state;

    public DiscoveredPlugin(PluginDescriptor descriptor, Path location, URLClassLoader classLoader) {
        this.descriptor = Objects.requireNonNull(descriptor, "descriptor");
        this.location = Objects.requireNonNull(location, "location");
        this.classLoader = Objects.requireNonNull(classLoader, "classLoader");
        this.state = PluginState.DISCOVERED;
    }

    public PluginDescriptor descriptor() {
        return descriptor;
    }

    public Path location() {
        return location;
    }

    public URLClassLoader classLoader() {
        return classLoader;
    }

    public PluginState state() {
        return state;
    }

    void setState(PluginState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    @Override
    public String toString() {
        return "DiscoveredPlugin{id='" + descriptor.id() + "', location=" + location + ", state=" + state + "}";
    }
}
