/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Objects;

/**
 * Directed WNF edge between two node ids.
 */
public final class Edge {
    private final String sourceId;
    private final String targetId;
    private final String kind;

    public Edge(String sourceId, String targetId, String kind) {
        this.sourceId = requireId(sourceId, "sourceId");
        this.targetId = requireId(targetId, "targetId");
        this.kind = kind == null ? "" : kind;
    }

    public String sourceId() { return sourceId; }
    public String targetId() { return targetId; }
    public String kind() { return kind; }

    private static String requireId(String id, String name) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return id;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Edge)) return false;
        Edge edge = (Edge) o;
        return sourceId.equals(edge.sourceId) && targetId.equals(edge.targetId) && kind.equals(edge.kind);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sourceId, targetId, kind);
    }

    @Override
    public String toString() {
        return "Edge[" + sourceId + " -> " + targetId + " (" + kind + ")]";
    }
}
