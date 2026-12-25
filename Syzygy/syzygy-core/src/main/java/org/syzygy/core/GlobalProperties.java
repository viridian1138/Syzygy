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

package org.syzygy.core;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Thread-safe global property holder for Syzygy runtime configuration.
 */
public final class GlobalProperties {

    /** Property key for the Syzygy server port. */
    public static final String PORT_KEY = "syzygy.port";

    private static final GlobalProperties INSTANCE = new GlobalProperties();

    private final ConcurrentMap<String, String> values = new ConcurrentHashMap<>();

    private GlobalProperties() {
        // singleton
    }

    /**
     * Returns the global instance.
     *
     * @return the singleton
     */
    public static GlobalProperties getInstance() {
        return INSTANCE;
    }

    /**
     * Gets a property value.
     *
     * @param key property key
     * @return the value, or {@code null} if not set
     * @throws IllegalArgumentException if the key is null or blank
     */
    public String get(String key) {
        return values.get(requireKey(key));
    }

    /**
     * Sets a property value.
     *
     * @param key property key
     * @param value property value
     * @throws IllegalArgumentException if the key is null or blank
     * @throws NullPointerException if the value is null
     */
    public void set(String key, String value) {
        values.put(requireKey(key), Objects.requireNonNull(value, "value"));
    }

    /**
     * Returns the configured port.
     *
     * @return the port
     * @throws IllegalStateException if the port is not configured
     * @throws NumberFormatException if the stored port is not an integer
     */
    public int getPort() {
        String value = get(PORT_KEY);
        if (value == null) {
            throw new IllegalStateException("Port not configured: " + PORT_KEY);
        }
        return Integer.parseInt(value);
    }

    /**
     * Sets the configured port.
     *
     * @param port TCP port
     * @throws IllegalArgumentException if the port is not positive
     */
    public void setPort(int port) {
        if (port <= 0) {
            throw new IllegalArgumentException("Port must be positive: " + port);
        }
        set(PORT_KEY, Integer.toString(port));
    }

    /**
     * Clears all properties. Intended for tests.
     */
    public void clear() {
        values.clear();
    }

    private static String requireKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Property key must not be null or blank");
        }
        return key;
    }
}
