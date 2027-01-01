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

package org.syzygy.app;

import org.syzygy.core.GlobalProperties;

/**
 * Syzygy application entry point.
 */
public final class Syzygy {

    static final String USAGE = "Usage: Syzygy <port>";

    private Syzygy() {
        // static entry point only
    }

    /**
     * Application entry point.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        int port = parsePortOrExit(args);
        GlobalProperties properties = GlobalProperties.getInstance();
        properties.setPort(port);
        configurePluginsDir(properties);
        System.out.println("Syzygy version 01/01/27 B -- 28 / Bugfix -- Tool Error Log  " );
        System.out.println("Syzygy starting on port " + port);
        String pluginsDir = properties.get(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY);
        if (pluginsDir != null && !pluginsDir.isBlank()) {
            System.out.println("Syzygy plugins dir: " + java.nio.file.Path.of(pluginsDir).toAbsolutePath().normalize());
        }
        bootstrap().start(properties);
    }

    static void configurePluginsDir(GlobalProperties properties) {
        String configured = properties.get(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY);
        if (configured != null && !configured.isBlank()) {
            return;
        }
        String env = System.getenv("SYZYGY_PLUGINS_DIR");
        if (env != null && !env.isBlank()) {
            properties.set(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY, env);
            return;
        }
        String sys = System.getProperty(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY);
        if (sys != null && !sys.isBlank()) {
            properties.set(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY, sys);
            return;
        }
        java.nio.file.Path runtime = java.nio.file.Path.of("plugins-runtime");
        if (java.nio.file.Files.isDirectory(runtime)) {
            properties.set(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY, runtime.toString());
            return;
        }
        java.nio.file.Path source = java.nio.file.Path.of("plugins");
        if (java.nio.file.Files.isDirectory(source)) {
            properties.set(org.syzygy.voyager.Voyager.PLUGINS_DIR_PROPERTY, source.toString());
        }
    }

    /**
     * Parses the port argument or exits with a usage message.
     *
     * @param args command-line arguments
     * @return validated port
     */
    static int parsePortOrExit(String[] args) {
        try {
            return parsePort(args);
        } catch (IllegalArgumentException e) {
            System.err.println(USAGE);
            System.exit(2);
            return -1;
        }
    }

    /**
     * Parses and validates the port argument.
     *
     * @param args command-line arguments
     * @return validated port
     * @throws IllegalArgumentException if the arguments are missing or invalid
     */
    static int parsePort(String[] args) {
        if (args == null || args.length != 1) {
            throw new IllegalArgumentException("Expected exactly one argument: <port>");
        }
        return parsePort(args[0]);
    }

    /**
     * Validates a port string.
     *
     * @param raw port argument
     * @return validated port
     * @throws IllegalArgumentException if the value is not a valid port
     */
    static int parsePort(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("Port is required");
        }
        final int port;
        try {
            port = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Port must be an integer: " + raw, e);
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port out of range: " + port);
        }
        return port;
    }

    static VoyagerBootstrap bootstrap() {
        return new RealVoyagerBootstrap();
    }
}
