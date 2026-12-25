/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.usage;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class Usage {
    private final String id;
    private final String pointId;
    private final String className;
    private final Map<String, String> attributes;
    private final String providingPluginId;

    public Usage(String id, String pointId, String className, Map<String, String> attributes, String providingPluginId) {
        this.id = Objects.requireNonNull(id, "id");
        this.pointId = Objects.requireNonNull(pointId, "pointId");
        this.className = Objects.requireNonNull(className, "className");
        this.providingPluginId = Objects.requireNonNull(providingPluginId, "providingPluginId");
        this.attributes = attributes == null || attributes.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
    }

    public String id() { return id; }
    public String pointId() { return pointId; }
    public String className() { return className; }
    public Map<String, String> attributes() { return attributes; }
    public String providingPluginId() { return providingPluginId; }
}
