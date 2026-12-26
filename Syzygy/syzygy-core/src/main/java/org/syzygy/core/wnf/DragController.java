/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;

/** Constrained drag of a single graph node, emitting position-change events. */
public final class DragController {

    public static final class PositionChange {
        private final String nodeId;
        private final Vec3 oldPosition;
        private final Vec3 newPosition;

        public PositionChange(String nodeId, Vec3 oldPosition, Vec3 newPosition) {
            this.nodeId = Objects.requireNonNull(nodeId, "nodeId");
            this.oldPosition = Objects.requireNonNull(oldPosition, "oldPosition");
            this.newPosition = Objects.requireNonNull(newPosition, "newPosition");
        }
        public String nodeId() { return nodeId; }
        public Vec3 oldPosition() { return oldPosition; }
        public Vec3 newPosition() { return newPosition; }
    }

    private final NodeGraph graph;
    private MoveConstraint constraint = MoveConstraint.free();
    private double gridSize = 0.0;
    private Bounds clampBounds;
    private Node activeNode;
    private Vec3 startNodePos;
    private Vec3 startHitPoint;
    private final ArrayList<PositionChange> events = new ArrayList<>();

    public DragController(NodeGraph graph) {
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    public void setConstraint(MoveConstraint constraint) {
        this.constraint = Objects.requireNonNull(constraint, "constraint");
    }

    public void setGridSize(double gridSize) {
        if (!Double.isFinite(gridSize) || gridSize < 0) {
            throw new IllegalArgumentException("gridSize must be finite and >= 0");
        }
        this.gridSize = gridSize;
    }

    public void setClampBounds(Bounds clampBounds) {
        this.clampBounds = clampBounds;
    }

    public List<PositionChange> events() {
        return Collections.unmodifiableList(events);
    }

    public boolean isActive() { return activeNode != null; }
    public Node activeNode() { return activeNode == null ? null : activeNode.copy(); }

    public void begin(String nodeId, Ray ray) {
        Objects.requireNonNull(ray, "ray");
        Node node = graph.node(Objects.requireNonNull(nodeId, "nodeId"));
        if (node == null) {
            throw new IllegalArgumentException("unknown node: " + nodeId);
        }
        activeNode = node;
        startNodePos = node.position();
        double t = HitTest.intersectRayAabb(ray, node.bounds());
        startHitPoint = t >= 0 ? ray.at(t) : ray.at(0);
    }

    public Vec3 update(Ray ray) {
        Objects.requireNonNull(ray, "ray");
        if (activeNode == null) {
            throw new IllegalStateException("drag not active");
        }
        Vec3 hit = closestPointOnRay(ray, startHitPoint);
        Vec3 target = startNodePos.add(hit.sub(startHitPoint));
        target = constraint.apply(startNodePos, target);
        target = snap(target);
        target = clamp(target, activeNode.halfExtents());
        Vec3 old = activeNode.position();
        if (!old.equals(target)) {
            activeNode.setPosition(target);
            events.add(new PositionChange(activeNode.id(), old, target));
        }
        return activeNode.position();
    }

    public void end() {
        activeNode = null;
        startNodePos = null;
        startHitPoint = null;
    }

    private static Vec3 closestPointOnRay(Ray ray, Vec3 point) {
        Vec3 dir = ray.direction();
        double len2 = dir.dot(dir);
        double t = point.sub(ray.origin()).dot(dir) / len2;
        return ray.at(t);
    }

    private Vec3 snap(Vec3 p) {
        if (gridSize <= 0) return p;
        return new Vec3(snap(p.x()), snap(p.y()), snap(p.z()));
    }

    private double snap(double v) {
        return Math.round(v / gridSize) * gridSize;
    }

    private Vec3 clamp(Vec3 p, Vec3 half) {
        if (clampBounds == null) return p;
        double minX = clampBounds.min().x() + half.x();
        double maxX = clampBounds.max().x() - half.x();
        double minY = clampBounds.min().y() + half.y();
        double maxY = clampBounds.max().y() - half.y();
        double minZ = clampBounds.min().z() + half.z();
        double maxZ = clampBounds.max().z() - half.z();
        return new Vec3(clamp(p.x(), minX, maxX), clamp(p.y(), minY, maxY), clamp(p.z(), minZ, maxZ));
    }

    private static double clamp(double v, double min, double max) {
        if (min > max) {
            double mid = (min + max) / 2.0;
            return mid;
        }
        return Math.max(min, Math.min(max, v));
    }
}
