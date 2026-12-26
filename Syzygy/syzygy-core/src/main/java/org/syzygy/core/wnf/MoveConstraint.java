/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Objects;

/** Constrains 3D drag movement. */
public final class MoveConstraint {
    public enum Mode { FREE, PLANE, AXIS }

    private final Mode mode;
    private final Vec3 axis;

    private MoveConstraint(Mode mode, Vec3 axis) {
        this.mode = mode;
        this.axis = axis;
    }

    public static MoveConstraint free() {
        return new MoveConstraint(Mode.FREE, null);
    }

    public static MoveConstraint axis(Vec3 axis) {
        return new MoveConstraint(Mode.AXIS, normalize(axis, "axis"));
    }

    public static MoveConstraint plane(Vec3 normal) {
        return new MoveConstraint(Mode.PLANE, normalize(normal, "normal"));
    }

    public Mode mode() { return mode; }
    public Vec3 axis() { return axis; }

    public Vec3 apply(Vec3 start, Vec3 target) {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(target, "target");
        Vec3 delta = target.sub(start);
        switch (mode) {
            case FREE:
                return target;
            case AXIS: {
                double t = delta.dot(axis);
                return start.add(axis.scale(t));
            }
            case PLANE: {
                double t = delta.dot(axis); // axis is plane normal
                return target.sub(axis.scale(t));
            }
            default:
                return target;
        }
    }

    private static Vec3 normalize(Vec3 v, String name) {
        Objects.requireNonNull(v, name);
        double len = Math.sqrt(v.x() * v.x() + v.y() * v.y() + v.z() * v.z());
        if (len < 1e-12) {
            throw new IllegalArgumentException(name + " must not be zero");
        }
        return new Vec3(v.x() / len, v.y() / len, v.z() / len);
    }
}
