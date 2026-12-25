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

import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertTrue;

import java.net.URL;

/**
 * Tests for Voyager plugin classloader JVM-package delegation.
 */
public final class PluginClassLoaderTest {

    private PluginClassLoaderTest() {
        // static test methods only
    }

    public static void testRecognizesJvmProvidedPackages() {
        assertTrue(PluginClassLoader.isJvmProvided("java.lang.String"));
        assertTrue(PluginClassLoader.isJvmProvided("java.util.List"));
        assertTrue(PluginClassLoader.isJvmProvided("javax.net.ssl.SSLContext"));
        assertTrue(PluginClassLoader.isJvmProvided("com.sun.net.httpserver.HttpServer"));
        assertFalse(PluginClassLoader.isJvmProvided("org.syzygy.core.CoreModule"));
        assertFalse(PluginClassLoader.isJvmProvided("com.example.Plugin"));
    }

    public static void testDelegatesJavaImportsToPlatform() throws Exception {
        try (PluginClassLoader cl = new PluginClassLoader(new URL[0])) {
            Class<?> loaded = cl.loadClass("java.sql.Date");
            assertNotNull(loaded);
            assertTrue(ClassLoader.getPlatformClassLoader() == loaded.getClassLoader(),
                    "java.* must be delegated to platform classloader");
        }
    }
}
