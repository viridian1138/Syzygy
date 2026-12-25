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

import java.net.URL;
import java.net.URLClassLoader;

/**
 * Per-plugin classloader.
 *
 * <p>Unlike OSGi, JVM/platform-provided packages are always delegated to the platform
 * classloader regardless of plugin.json contents.</p>
 */
public final class PluginClassLoader extends URLClassLoader {

    private final ClassLoader platform;

    public PluginClassLoader(URL[] urls) {
        this(urls, Voyager.class.getClassLoader());
    }

    public PluginClassLoader(URL[] urls, ClassLoader parent) {
        super(urls, parent);
        this.platform = ClassLoader.getPlatformClassLoader();
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (isJvmProvided(name)) {
            Class<?> c = platform.loadClass(name);
            if (resolve) {
                resolveClass(c);
            }
            return c;
        }
        return super.loadClass(name, resolve);
    }

    static boolean isJvmProvided(String className) {
        return className.startsWith("java.")
                || className.startsWith("javax.")
                || className.startsWith("com.sun.")
                || className.equals("java")
                || className.equals("javax")
                || className.equals("com.sun");
    }
}
