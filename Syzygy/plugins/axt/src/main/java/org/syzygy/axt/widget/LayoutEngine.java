/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.ArrayList;
import java.util.List;

import org.syzygy.axt.Vector3;

/**
 * Pure layout math for panel children.
 */
public final class LayoutEngine {

    private LayoutEngine() {}

    public static final class LayoutResult {
        public final Widget widget;
        public final Vector3 position;
        public LayoutResult(Widget widget, Vector3 position) {
            this.widget = widget;
            this.position = position;
        }
    }

    public static List<LayoutResult> layout(List<? extends Widget> children, LayoutMode mode,
                                            double spacing, double paddingX, double paddingY,
                                            double itemWidth, double itemHeight) {
        List<LayoutResult> out = new ArrayList<>();
        if (children == null) {
            return out;
        }
        double x = paddingX;
        double y = -paddingY;
        for (Widget child : children) {
            Vector3 pos;
            switch (mode) {
                case ROW:
                    pos = new Vector3(x, y, 0);
                    x += itemWidth + spacing;
                    break;
                case COLUMN:
                    pos = new Vector3(x, y, 0);
                    y -= (itemHeight + spacing);
                    break;
                case ABSOLUTE:
                default:
                    pos = child.position().copy();
                    break;
            }
            out.add(new LayoutResult(child, pos));
        }
        return out;
    }
}
