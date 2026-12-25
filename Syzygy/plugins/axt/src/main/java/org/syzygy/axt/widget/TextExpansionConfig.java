/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

/**
 * Accessibility configuration for text expansion on selection.
 *
 * <p>The requested expansion factor is clamped into [1.0, max] so text never
 * shrinks or grows beyond the configured maximum.</p>
 */
public final class TextExpansionConfig {

    public static final double DEFAULT_FACTOR = 1.8;
    public static final double DEFAULT_MAX = 3.0;

    private final double factor;
    private final double max;

    public TextExpansionConfig() {
        this(DEFAULT_FACTOR, DEFAULT_MAX);
    }

    public TextExpansionConfig(double factor, double max) {
        if (!Double.isFinite(factor) || !Double.isFinite(max)) {
            throw new IllegalArgumentException("Expansion factor and max must be finite");
        }
        if (max < 1.0) {
            throw new IllegalArgumentException("Expansion max must be >= 1.0");
        }
        this.max = max;
        this.factor = clamp(factor);
    }

    public double factor() { return factor; }
    public double max() { return max; }

    public double clamp(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Expansion value must be finite");
        }
        return Math.min(max, Math.max(1.0, value));
    }
}
