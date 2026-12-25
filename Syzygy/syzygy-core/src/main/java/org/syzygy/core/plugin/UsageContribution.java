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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Declares a contribution to a usage point.
 */
public final class UsageContribution {

    private final String usagePoint;
    private final String className;
    private final Map<String, String> attributes;

    public UsageContribution(String usagePoint, String className, Map<String, String> attributes) {
        this.usagePoint = requireNonBlank(usagePoint, "Usage point id");
        this.className = requireNonBlank(className, "Contribution class");
        this.attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes == null
                ? Collections.emptyMap() : attributes));
    }

    public String usagePoint() {
        return usagePoint;
    }

    public String className() {
        return className;
    }

    public Map<String, String> attributes() {
        return attributes;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof UsageContribution)) {
            return false;
        }
        UsageContribution other = (UsageContribution) obj;
        return usagePoint.equals(other.usagePoint)
                && className.equals(other.className)
                && attributes.equals(other.attributes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(usagePoint, className, attributes);
    }

    @Override
    public String toString() {
        return "UsageContribution{usagePoint='" + usagePoint + "', className='"
                + className + "', attributes=" + attributes + "}";
    }

    private static String requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be null or blank");
        }
        return value;
    }
}
