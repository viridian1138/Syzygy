/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.List;
import java.util.Objects;

/** Deterministic ray hit-testing against node bounds. */
public final class HitTest {
    private HitTest() {}

    public static Node nearest(Ray ray, NodeGraph graph) {
        Objects.requireNonNull(ray, "ray");
        Objects.requireNonNull(graph, "graph");
        List<Node> nodes = graph.allNodes();
        Node best = null;
        double bestT = Double.POSITIVE_INFINITY;
        for (Node node : nodes) {
            double t = intersectRayAabb(ray, node.bounds());
            if (t < 0) continue;
            if (best == null || t < bestT - 1e-9
                    || (Math.abs(t - bestT) <= 1e-9 && node.id().compareTo(best.id()) < 0)) {
                best = node;
                bestT = t;
            }
        }
        return best;
    }

    /** Returns ray parameter t of intersection, or -1 if no hit. */
    public static double intersectRayAabb(Ray ray, Bounds bounds) {
        Objects.requireNonNull(ray, "ray");
        Objects.requireNonNull(bounds, "bounds");
        double tmin = Double.NEGATIVE_INFINITY;
        double tmax = Double.POSITIVE_INFINITY;
        double[][] axes = {
                {ray.origin().x(), ray.direction().x(), bounds.min().x(), bounds.max().x()},
                {ray.origin().y(), ray.direction().y(), bounds.min().y(), bounds.max().y()},
                {ray.origin().z(), ray.direction().z(), bounds.min().z(), bounds.max().z()}
        };
        for (double[] a : axes) {
            double o = a[0], d = a[1], min = a[2], max = a[3];
            if (Math.abs(d) < 1e-12) {
                if (o < min || o > max) return -1;
            } else {
                double inv = 1.0 / d;
                double t1 = (min - o) * inv;
                double t2 = (max - o) * inv;
                if (t1 > t2) { double tmp = t1; t1 = t2; t2 = tmp; }
                tmin = Math.max(tmin, t1);
                tmax = Math.min(tmax, t2);
                if (tmin > tmax) return -1;
            }
        }
        if (tmax < 0) return -1;
        return tmin >= 0 ? tmin : tmax;
    }
}
