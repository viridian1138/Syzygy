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

package org.syzygy.core.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.syzygy.core.plugin.Dependency;
import org.syzygy.core.plugin.PluginDescriptor;
import org.syzygy.core.plugin.UsageContribution;
import org.syzygy.core.plugin.UsagePointDeclaration;
import org.syzygy.core.plugin.VersionRange;

/**
 * Parses plugin descriptor JSON into model objects.
 */
public final class PluginJsonParser {

    private PluginJsonParser() {
        // utility class
    }

    /**
     * Parses a plugin descriptor.
     *
     * @param text JSON text
     * @return descriptor
     * @throws JsonException if malformed or invalid
     */
    public static PluginDescriptor parse(String text) {
        Map<String, Object> root = Json.parseObject(text);
        rejectUnknownFields(root, Set.of("id", "name", "version", "activator", "autoStart", "requires", "usagePoints", "usages"), "plugin descriptor");

        String id = requiredString(root, "id");
        String version = requiredString(root, "version");
        String name = optionalString(root, "name");
        String activator = optionalString(root, "activator");
        boolean autoStart = optionalBoolean(root, "autoStart", false);

        List<Dependency> requires = parseRequires(root.get("requires"));
        List<UsagePointDeclaration> usagePoints = parseUsagePoints(root.get("usagePoints"));
        List<UsageContribution> usages = parseUsages(root.get("usages"));

        validateDuplicateUsagePoints(usagePoints);

        try {
            return new PluginDescriptor(id, name, version, activator, autoStart, requires, usagePoints, usages);
        } catch (IllegalArgumentException e) {
            throw new JsonException(e.getMessage(), e);
        }
    }

    private static List<Dependency> parseRequires(Object value) {
        if (value == null) {
            return List.of();
        }
        List<Object> array = expectArray(value, "requires");
        List<Dependency> result = new ArrayList<>();
        for (Object item : array) {
            Map<String, Object> obj = expectObject(item, "requires entry");
            rejectUnknownFields(obj, Set.of("id", "version"), "requires entry");
            String id = requiredString(obj, "id");
            String rangeText = optionalString(obj, "version");
            VersionRange range = null;
            if (rangeText != null) {
                try {
                    range = VersionRange.parse(rangeText);
                } catch (IllegalArgumentException e) {
                    throw new JsonException("Invalid version range for dependency '" + id + "': " + e.getMessage(), e);
                }
            }
            result.add(new Dependency(id, range));
        }
        return result;
    }

    private static List<UsagePointDeclaration> parseUsagePoints(Object value) {
        if (value == null) {
            return List.of();
        }
        List<Object> array = expectArray(value, "usagePoints");
        List<UsagePointDeclaration> result = new ArrayList<>();
        for (Object item : array) {
            Map<String, Object> obj = expectObject(item, "usagePoints entry");
            rejectUnknownFields(obj, Set.of("id", "name", "description"), "usagePoints entry");
            String id = requiredString(obj, "id");
            String name = optionalString(obj, "name");
            String description = optionalString(obj, "description");
            result.add(new UsagePointDeclaration(id, name, description));
        }
        return result;
    }

    private static List<UsageContribution> parseUsages(Object value) {
        if (value == null) {
            return List.of();
        }
        List<Object> array = expectArray(value, "usages");
        List<UsageContribution> result = new ArrayList<>();
        for (Object item : array) {
            Map<String, Object> obj = expectObject(item, "usages entry");
            rejectUnknownFields(obj, Set.of("usagePoint", "class", "attributes"), "usages entry");
            String usagePoint = requiredString(obj, "usagePoint");
            String className = requiredString(obj, "class");
            Map<String, String> attributes = parseAttributes(obj.get("attributes"));
            result.add(new UsageContribution(usagePoint, className, attributes));
        }
        return result;
    }

    private static Map<String, String> parseAttributes(Object value) {
        if (value == null) {
            return Map.of();
        }
        Map<String, Object> obj = expectObject(value, "attributes");
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : obj.entrySet()) {
            Object v = entry.getValue();
            if (v == null) {
                result.put(entry.getKey(), null);
            } else if (v instanceof String || v instanceof Number || v instanceof Boolean) {
                result.put(entry.getKey(), String.valueOf(v));
            } else {
                throw new JsonException("Attribute '" + entry.getKey() + "' must be a scalar value");
            }
        }
        return result;
    }

    private static void validateDuplicateUsagePoints(List<UsagePointDeclaration> usagePoints) {
        Set<String> seen = new LinkedHashSet<>();
        for (UsagePointDeclaration point : usagePoints) {
            if (!seen.add(point.id())) {
                throw new JsonException("Duplicate usage point id '" + point.id() + "'");
            }
        }
    }

    private static void rejectUnknownFields(Map<String, Object> obj, Set<String> allowed, String name) {
        for (String key : obj.keySet()) {
            if (!allowed.contains(key)) {
                throw new JsonException("Unknown field '" + key + "' in " + name);
            }
        }
    }

    private static String requiredString(Map<String, Object> obj, String field) {
        Object value = obj.get(field);
        if (!(value instanceof String) || ((String) value).isBlank()) {
            throw new JsonException("Missing required string field '" + field + "'");
        }
        return (String) value;
    }

    private static String optionalString(Map<String, Object> obj, String field) {
        Object value = obj.get(field);
        if (value == null) {
            return null;
        }
        if (!(value instanceof String)) {
            throw new JsonException("Field '" + field + "' must be a string");
        }
        return (String) value;
    }

    private static boolean optionalBoolean(Map<String, Object> obj, String field, boolean defaultValue) {
        Object value = obj.get(field);
        if (value == null) {
            return defaultValue;
        }
        if (!(value instanceof Boolean)) {
            throw new JsonException("Field '" + field + "' must be a boolean");
        }
        return ((Boolean) value).booleanValue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> expectObject(Object value, String name) {
        if (!(value instanceof Map)) {
            throw new JsonException("Expected object for " + name);
        }
        return (Map<String, Object>) value;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> expectArray(Object value, String name) {
        if (!(value instanceof List)) {
            throw new JsonException("Expected array for " + name);
        }
        return (List<Object>) value;
    }
}
