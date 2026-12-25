/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

/**
 * Minimal 4x4 matrix math (row-major) for transform composition tests.
 */
public final class Mat4 {
    private Mat4() {}

    public static double[] identity() {
        return new double[] {
                1,0,0,0,
                0,1,0,0,
                0,0,1,0,
                0,0,0,1
        };
    }

    public static double[] translation(double x, double y, double z) {
        double[] m = identity();
        m[3] = x; m[7] = y; m[11] = z;
        return m;
    }

    public static double[] compose(Vector3 position, Vector3 scale) {
        double[] m = identity();
        m[0] = scale.getX();
        m[5] = scale.getY();
        m[10] = scale.getZ();
        m[3] = position.getX();
        m[7] = position.getY();
        m[11] = position.getZ();
        return m;
    }

    public static double[] multiply(double[] a, double[] b) {
        double[] r = new double[16];
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                double sum = 0;
                for (int k = 0; k < 4; k++) {
                    sum += a[row * 4 + k] * b[k * 4 + col];
                }
                r[row * 4 + col] = sum;
            }
        }
        return r;
    }

    public static Vector3 translation(double[] m) {
        return new Vector3(m[3], m[7], m[11]);
    }

    public static boolean equals(double[] a, double[] b, double eps) {
        if (a == null || b == null || a.length != 16 || b.length != 16) return false;
        for (int i = 0; i < 16; i++) {
            if (Math.abs(a[i] - b[i]) > eps) return false;
        }
        return true;
    }
}
