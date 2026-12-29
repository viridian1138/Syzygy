/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

public final class Vector3 {
    private double x;
    private double y;
    private double z;

    public Vector3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static Vector3 zero() { return new Vector3(0, 0, 0); }
    public static Vector3 one() { return new Vector3(1, 1, 1); }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getZ() { return z; }

    public void set(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setZ(double z) { this.z = z; }

    public Vector3 copy() { return new Vector3(x, y, z); }
}
