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

package org.syzygy.core.plugin;

import org.syzygy.core.PreStopHook;
import org.syzygy.core.usage.UsageRegistry;

/**
 * Context provided to a plugin activator by Voyager.
 */
public interface PluginContext {

    /**
     * Returns a global property value.
     *
     * @param key property key
     * @return value or null
     */
    String getProperty(String key);

    /**
     * Gets a registered service.
     *
     * @param type service type
     * @param <T> type
     * @return service or null
     */
    <T> T getService(Class<T> type);

    /**
     * Registers a service implementation.
     *
     * @param type service type
     * @param impl implementation
     * @param <T> type
     */
    <T> void registerService(Class<T> type, T impl);

    /**
     * Registers a pre-stop hook for this plugin.
     *
     * @param hook hook to invoke before this plugin stops
     */
    void registerPreStopHook(PreStopHook hook);

    /**
     * Returns the usage registry.
     *
     * @return usage registry
     */
    UsageRegistry getUsageRegistry();

    /**
     * Returns Voyager administrative controls.
     *
     * @return admin interface
     */
    VoyagerAdmin getVoyagerAdmin();
}
