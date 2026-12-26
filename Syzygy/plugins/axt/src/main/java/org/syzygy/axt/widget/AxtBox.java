/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;

public final class AxtBox extends AxtNodePrimitive {

    private double width = 0.5;
    private double height = 0.5;
    private double depth = 0.5;

    public AxtBox(String label, String nodeId) {
        super(label, nodeId);
    }

    public static AxtBox create(GraphicsContext gc, String label, String nodeId,
                                double width, double height, double depth, String color, String eventPath) {
        AxtBox box = new AxtBox(label, nodeId);
        box.setSize(width, height, depth);
        if (color != null) box.setColor(color);
        box.setEventPath(eventPath);
        box.emitInto(gc);
        return box;
    }

    public void setSize(double width, double height, double depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    @Override
    public String emit(JsContext ctx) {
        assignId(ctx, "axtBox");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        emitCommonHeader(js, name, "axt-box");
        js.line("{");
        js.line("  const boxGeometry = new THREE.BoxGeometry("
                + JsBuilder.number(width) + ", " + JsBuilder.number(height) + ", " + JsBuilder.number(depth) + ");");
        js.line("  const boxMaterial = new THREE.MeshPhongMaterial({ color: " + color + ", side: THREE.DoubleSide });");
        js.line("  const boxMesh = new THREE.Mesh(boxGeometry, boxMaterial);");
        js.line("  " + name + ".add(boxMesh);");
        js.append(TextPlaneEmitter.emit(name, "boxLabelMesh", label,
                round(width * 0.9), round(height * 0.6), fontSize, labelColor, round(depth / 2 + 0.001), "  "));
        emitCommonFooter(js, name, "boxMaterial");
        js.line("}");
        return js.build();
    }

    private static double round(double value) {
        return Math.round(value * 1000000.0) / 1000000.0;
    }
}
