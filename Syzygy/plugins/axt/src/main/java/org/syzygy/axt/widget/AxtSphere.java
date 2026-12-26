/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;

public final class AxtSphere extends AxtNodePrimitive {

    private double radius = 0.3;

    public AxtSphere(String label, String nodeId) {
        super(label, nodeId);
        setColor("0x44ccff");
    }

    public static AxtSphere create(GraphicsContext gc, String label, String nodeId,
                                   double radius, String color, String eventPath) {
        AxtSphere sphere = new AxtSphere(label, nodeId);
        sphere.setRadius(radius);
        if (color != null) sphere.setColor(color);
        sphere.setEventPath(eventPath);
        sphere.emitInto(gc);
        return sphere;
    }

    public void setRadius(double radius) { this.radius = radius; }

    @Override
    public String emit(JsContext ctx) {
        assignId(ctx, "axtSphere");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        emitCommonHeader(js, name, "axt-sphere");
        js.line("{");
        js.line("  const sphereGeometry = new THREE.SphereGeometry("
                + JsBuilder.number(radius) + ", 16, 12);");
        js.line("  const sphereMaterial = new THREE.MeshPhongMaterial({ color: " + color + ", side: THREE.DoubleSide });");
        js.line("  const sphereMesh = new THREE.Mesh(sphereGeometry, sphereMaterial);");
        js.line("  " + name + ".add(sphereMesh);");
        js.append(TextPlaneEmitter.emit(name, "sphereLabelMesh", label,
                round(radius * 1.6), round(radius * 0.6), fontSize, labelColor, round(radius + 0.001), "  "));
        emitCommonFooter(js, name, "sphereMaterial");
        js.line("}");
        return js.build();
    }

    private static double round(double value) {
        return Math.round(value * 1000000.0) / 1000000.0;
    }
}
