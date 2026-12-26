/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Objects;

/**
 * Axis-aligned bounds for WNF nodes/graphs.
 */
public final class Bounds {
    private final Vec3 min;
    private final Vec3 max;

    public Bounds(Vec3 min, Vec3 max) {
        this.min = Objects.requireNonNull(min, "min");
        this.max = Objects.requireNonNull(max, "max");
        if (min.x() > max.x() || min.y() > max.y() || min.z() > max.z()) {
            throw new IllegalArgumentException("min must be <= max: " + min + " " + max);
        }
    }

    public static Bounds ofPoint(Vec3 point) {
        return new Bounds(point, point);
    }

    public static Bounds ofPoints(Vec3 a, Vec3 b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        return new Bounds(a.min(b), a.max(b));
    }

    public Vec3 min() { return min; }
    public Vec3 max() { return max; }

    public Vec3 center() {
        return new Vec3((min.x() + max.x()) / 2.0, (min.y() + max.y()) / 2.0, (min.z() + max.z()) / 2.0);
    }

    public Vec3 size() {
        return new Vec3(max.x() - min.x(), max.y() - min.y(), max.z() - min.z());
    }

    public boolean contains(Vec3 point) {
        Objects.requireNonNull(point, "point");
        return point.x() >= min.x() && point.x() <= max.x()
                && point.y() >= min.y() && point.y() <= max.y()
                && point.z() >= min.z() && point.z() <= max.z();
    }

    public Bounds union(Bounds other) {
        Objects.requireNonNull(other, "other");
        return new Bounds(min.min(other.min), max.max(other.max));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Bounds)) return false;
        Bounds bounds = (Bounds) o;
        return min.equals(bounds.min) && max.equals(bounds.max);
    }

    @Override
    public int hashCode() {
        return Objects.hash(min, max);
    }

    @Override
    public String toString() {
        return "Bounds[" + min + " .. " + max + "]";
    }
}
