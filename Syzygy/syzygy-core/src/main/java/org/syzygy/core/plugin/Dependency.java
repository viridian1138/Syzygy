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

import java.util.Objects;

/**
 * Declares a dependency on another plugin.
 */
public final class Dependency {

    private final String id;
    private final VersionRange versionRange;

    public Dependency(String id, VersionRange versionRange) {
        this.id = requireNonBlank(id, "Dependency id");
        this.versionRange = versionRange;
    }

    public String id() {
        return id;
    }

    public VersionRange versionRange() {
        return versionRange;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Dependency)) {
            return false;
        }
        Dependency other = (Dependency) obj;
        return id.equals(other.id) && Objects.equals(versionRange, other.versionRange);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, versionRange);
    }

    @Override
    public String toString() {
        return "Dependency{id='" + id + "', version=" + versionRange + "}";
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be null or blank");
        }
        return value;
    }
}
