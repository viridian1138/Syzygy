/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Mutable WNF node model. Deterministic snapshots are provided via copy().
 */
public final class Node {
    private final String id;
    private String label;
    private String kind;
    private Vec3 position;
    private Vec3 rotation;
    private Vec3 scale;
    private final LinkedHashMap<String, String> properties = new LinkedHashMap<>();
    private Vec3 halfExtents;

    public Node(String id, String label, String kind, Vec3 position, Vec3 rotation, Vec3 scale,
                Map<String, String> properties) {
        this(id, label, kind, position, rotation, scale, Vec3.ZERO, properties);
    }

    public Node(String id, String label, String kind, Vec3 position, Vec3 rotation, Vec3 scale,
                Vec3 halfExtents, Map<String, String> properties) {
        this.id = requireId(id);
        this.label = label == null ? "" : label;
        this.kind = kind == null ? "" : kind;
        this.position = Objects.requireNonNull(position, "position");
        this.rotation = Objects.requireNonNull(rotation, "rotation");
        this.scale = Objects.requireNonNull(scale, "scale");
        this.halfExtents = Objects.requireNonNull(halfExtents, "halfExtents");
        if (properties != null) {
            this.properties.putAll(properties);
        }
    }

    public static Node of(String id, String label, String kind, Vec3 position) {
        return new Node(id, label, kind, position, Vec3.ZERO, Vec3.ONE, Map.of());
    }

    public String id() { return id; }
    public String label() { return label; }
    public String kind() { return kind; }
    public Vec3 position() { return position; }
    public Vec3 rotation() { return rotation; }
    public Vec3 scale() { return scale; }
    public Vec3 halfExtents() { return halfExtents; }
    public Map<String, String> properties() { return Collections.unmodifiableMap(properties); }

    public void setLabel(String label) { this.label = label == null ? "" : label; }
    public void setKind(String kind) { this.kind = kind == null ? "" : kind; }
    public void setPosition(Vec3 position) { this.position = Objects.requireNonNull(position, "position"); }
    public void setRotation(Vec3 rotation) { this.rotation = Objects.requireNonNull(rotation, "rotation"); }
    public void setScale(Vec3 scale) { this.scale = Objects.requireNonNull(scale, "scale"); }
    public void setHalfExtents(Vec3 halfExtents) { this.halfExtents = Objects.requireNonNull(halfExtents, "halfExtents"); }

    public void setProperty(String key, String value) {
        properties.put(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
    }

    public String property(String key) {
        return properties.get(Objects.requireNonNull(key, "key"));
    }

    public Bounds bounds() {
        return new Bounds(position.sub(halfExtents), position.add(halfExtents));
    }

    public Node copy() {
        return new Node(id, label, kind, position, rotation, scale, halfExtents, properties);
    }

    private static String requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("id is required");
        }
        return id;
    }
}
