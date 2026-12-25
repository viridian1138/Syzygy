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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Describes a plugin as declared in {@code plugin.json}.
 */
public final class PluginDescriptor {

    private final String id;
    private final String name;
    private final String version;
    private final String activator;
    private final boolean autoStart;
    private final List<Dependency> requires;
    private final List<UsagePointDeclaration> usagePoints;
    private final List<UsageContribution> usages;

    public PluginDescriptor(String id,
                            String name,
                            String version,
                            String activator,
                            boolean autoStart,
                            List<Dependency> requires,
                            List<UsagePointDeclaration> usagePoints,
                            List<UsageContribution> usages) {
        this.id = requireNonBlank(id, "Plugin id");
        this.version = requireNonBlank(version, "Plugin version");
        // Validate version format early.
        Version.parse(this.version);
        this.name = name;
        this.activator = activator;
        this.autoStart = autoStart;
        this.requires = immutableCopy(requires);
        this.usagePoints = immutableCopy(usagePoints);
        this.usages = immutableCopy(usages);
    }

    public String id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String version() {
        return version;
    }

    public String activator() {
        return activator;
    }

    public boolean autoStart() {
        return autoStart;
    }

    public List<Dependency> requires() {
        return requires;
    }

    public List<UsagePointDeclaration> usagePoints() {
        return usagePoints;
    }

    public List<UsageContribution> usages() {
        return usages;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof PluginDescriptor)) {
            return false;
        }
        PluginDescriptor other = (PluginDescriptor) obj;
        return autoStart == other.autoStart
                && id.equals(other.id)
                && Objects.equals(name, other.name)
                && version.equals(other.version)
                && Objects.equals(activator, other.activator)
                && requires.equals(other.requires)
                && usagePoints.equals(other.usagePoints)
                && usages.equals(other.usages);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, version, activator, autoStart, requires, usagePoints, usages);
    }

    @Override
    public String toString() {
        return "PluginDescriptor{id='" + id + "', name='" + name + "', version='" + version
                + "', activator='" + activator + "', autoStart=" + autoStart
                + ", requires=" + requires + ", usagePoints=" + usagePoints
                + ", usages=" + usages + "}";
    }

    private static <T> List<T> immutableCopy(List<T> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be null or blank");
        }
        return value;
    }
}
