/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.Objects;

/** Immutable ray for 3D hit-testing. */
public final class Ray {
    private final Vec3 origin;
    private final Vec3 direction;

    public Ray(Vec3 origin, Vec3 direction) {
        this.origin = Objects.requireNonNull(origin, "origin");
        this.direction = Objects.requireNonNull(direction, "direction");
        if (direction.x() == 0 && direction.y() == 0 && direction.z() == 0) {
            throw new IllegalArgumentException("direction must not be zero");
        }
    }

    public Vec3 origin() { return origin; }
    public Vec3 direction() { return direction; }

    public Vec3 at(double t) {
        return origin.add(direction.scale(t));
    }
}
