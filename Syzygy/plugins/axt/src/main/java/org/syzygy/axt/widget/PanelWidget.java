/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.List;
import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;

/**
 * 2D panel container with simple layout.
 */
public final class PanelWidget extends GroupWidget {

    private LayoutMode layoutMode = LayoutMode.ABSOLUTE;
    private double spacing = 0.1;
    private double paddingX = 0.0;
    private double paddingY = 0.0;
    private double itemWidth = 1.0;
    private double itemHeight = 0.3;
    private double width = 1.0;
    private double height = 1.0;

    public static PanelWidget create(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        PanelWidget p = new PanelWidget();
        String local = gc.generateNewObjectName("panel");
        String ctx = root(gc) + "." + local;
        p.setGroupContext(ctx);
        gc.appendJs("{\n");
        gc.appendJs("  const " + local + " = new THREE.Group();\n");
        gc.appendJs("  " + ctx + " = " + local + ";\n");
        gc.appendJs("}\n");
        return p;
    }

    public PanelWidget layout(LayoutMode mode) { this.layoutMode = mode; return this; }
    public PanelWidget spacing(double spacing) { this.spacing = spacing; return this; }
    public PanelWidget padding(double x, double y) { this.paddingX = x; this.paddingY = y; return this; }
    public PanelWidget itemSize(double w, double h) { this.itemWidth = w; this.itemHeight = h; return this; }
    public PanelWidget size(double w, double h) { this.width = w; this.height = h; return this; }

    public LayoutMode layoutMode() { return layoutMode; }
    public double spacing() { return spacing; }
    public double paddingX() { return paddingX; }
    public double paddingY() { return paddingY; }
    public double itemWidth() { return itemWidth; }
    public double itemHeight() { return itemHeight; }

    public void layoutChildren() {
        List<LayoutEngine.LayoutResult> results = LayoutEngine.layout(children(), layoutMode, spacing, paddingX, paddingY, itemWidth, itemHeight);
        for (LayoutEngine.LayoutResult r : results) {
            r.widget.setPosition(r.position);
        }
    }

    @Override
    public String emit(JsContext ctx) {
        layoutChildren();
        assignId(ctx, "panel");
        String name = elementId();
        setGroupContext(name);
        StringBuilder sb = new StringBuilder();
        sb.append("const ").append(name).append(" = new THREE.Group();\n");
        sb.append(name).append(".userData.kind = ").append(JsBuilder.string("panel")).append(";\n");
        sb.append(name).append(".userData.size = [").append(JsBuilder.number(width)).append(", ").append(JsBuilder.number(height)).append("];\n");
        sb.append(name).append(".position.set(").append(JsBuilder.number(position().getX())).append(", ")
          .append(JsBuilder.number(position().getY())).append(", ").append(JsBuilder.number(position().getZ())).append(");\n");
        for (Widget child : children()) {
            String childJs = child.emit(ctx);
            if (childJs != null && !childJs.isEmpty()) {
                sb.append(childJs);
                if (!childJs.endsWith("\n")) sb.append('\n');
            }
            if (child.elementId() != null) {
                sb.append(name).append(".add(").append(child.elementId()).append(");\n");
            }
        }
        return sb.toString();
    }
}
