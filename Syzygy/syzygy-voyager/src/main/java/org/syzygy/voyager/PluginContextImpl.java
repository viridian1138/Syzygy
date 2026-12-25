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

import java.util.Objects;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.PreStopHook;
import org.syzygy.core.plugin.PluginContext;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.plugin.VoyagerAdmin;

/**
 * PluginContext implementation backed by Voyager.
 */
public final class PluginContextImpl implements PluginContext {

    private final String pluginId;
    private final GlobalProperties properties;
    private final ServiceRegistry services;
    private final UsageRegistry usageRegistry;
    private final VoyagerAdmin voyagerAdmin;
    private final Voyager voyager;

    public PluginContextImpl(String pluginId,
                             GlobalProperties properties,
                             ServiceRegistry services,
                             UsageRegistry usageRegistry,
                             VoyagerAdmin voyagerAdmin,
                             Voyager voyager) {
        this.pluginId = Objects.requireNonNull(pluginId, "pluginId");
        this.properties = Objects.requireNonNull(properties, "properties");
        this.services = Objects.requireNonNull(services, "services");
        this.usageRegistry = Objects.requireNonNull(usageRegistry, "usageRegistry");
        this.voyagerAdmin = Objects.requireNonNull(voyagerAdmin, "voyagerAdmin");
        this.voyager = Objects.requireNonNull(voyager, "voyager");
    }

    @Override
    public String getProperty(String key) {
        return properties.get(key);
    }

    @Override
    public <T> T getService(Class<T> type) {
        return services.get(type);
    }

    @Override
    public <T> void registerService(Class<T> type, T impl) {
        services.register(pluginId, type, impl);
    }

    @Override
    public void registerPreStopHook(PreStopHook hook) {
        voyager.registerPreStopHook(pluginId, hook);
    }

    @Override
    public UsageRegistry getUsageRegistry() {
        return usageRegistry;
    }

    @Override
    public VoyagerAdmin getVoyagerAdmin() {
        return voyagerAdmin;
    }

    public String pluginId() {
        return pluginId;
    }
}
