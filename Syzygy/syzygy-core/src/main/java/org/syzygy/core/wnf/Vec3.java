/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Objects;

/**
 * Immutable 3D vector for WNF node positions/rotation/scale.
 */
public final class Vec3 {
    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public static final Vec3 ONE = new Vec3(1, 1, 1);

    private final double x;
    private final double y;
    private final double z;

    public Vec3(double x, double y, double z) {
        this.x = requireFinite(x, "x");
        this.y = requireFinite(y, "y");
        this.z = requireFinite(z, "z");
    }

    public static Vec3 of(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }

    public Vec3 add(Vec3 other) {
        Objects.requireNonNull(other, "other");
        return new Vec3(x + other.x, y + other.y, z + other.z);
    }

    public Vec3 sub(Vec3 other) {
        Objects.requireNonNull(other, "other");
        return new Vec3(x - other.x, y - other.y, z - other.z);
    }

    public Vec3 scale(double factor) {
        requireFinite(factor, "factor");
        return new Vec3(x * factor, y * factor, z * factor);
    }

    public double dot(Vec3 other) {
        Objects.requireNonNull(other, "other");
        return x * other.x + y * other.y + z * other.z;
    }

    public Vec3 min(Vec3 other) {
        Objects.requireNonNull(other, "other");
        return new Vec3(Math.min(x, other.x), Math.min(y, other.y), Math.min(z, other.z));
    }

    public Vec3 max(Vec3 other) {
        Objects.requireNonNull(other, "other");
        return new Vec3(Math.max(x, other.x), Math.max(y, other.y), Math.max(z, other.z));
    }

    public double[] toArray() {
        return new double[] { x, y, z };
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vec3)) return false;
        Vec3 v = (Vec3) o;
        return Double.doubleToLongBits(x) == Double.doubleToLongBits(v.x)
                && Double.doubleToLongBits(y) == Double.doubleToLongBits(v.y)
                && Double.doubleToLongBits(z) == Double.doubleToLongBits(v.z);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Double.valueOf(x), Double.valueOf(y), Double.valueOf(z));
    }

    @Override
    public String toString() {
        return "Vec3[" + x + ", " + y + ", " + z + "]";
    }
}
