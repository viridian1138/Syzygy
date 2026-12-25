/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;

/**
 * Oriented pick-ray widget for an XR hand controller.
 *
 * <p>Patterned after CodeJ BoxWidget: a server-side widget that emits JS for a
 * THREE.js beam extending from the controller origin along its local -Z axis and
 * supports incremental position/rotation/length/visibility/designation updates
 * via GraphicsContext.</p>
 */
public final class PickRay extends AxtWidget {

    private final String hand;
    private double length = 3.0;
    private double thickness = 0.012;
    private String color = "0x00ffff";
    private String designated;

    public PickRay(String hand) {
        this.hand = hand == null ? "left" : hand;
        setVisible(false);
    }

    public static PickRay create(GraphicsContext gc, String hand) {
        Objects.requireNonNull(gc, "gc");
        PickRay ray = new PickRay(hand);
        ray.emitInto(gc);
        return ray;
    }

    public String hand() { return hand; }
    public double length() { return length; }
    public double thickness() { return thickness; }
    public String color() { return color; }
    public String designated() { return designated; }

    public void setLength(double length) {
        this.length = requirePositive(length, "length");
    }

    public void setThickness(double thickness) {
        this.thickness = requirePositive(thickness, "thickness");
    }

    public void setColor(String color) {
        this.color = Objects.requireNonNull(color, "color");
    }

    public void setLength(double length, GraphicsContext gc) {
        setLength(length);
        gc.appendJs(updateTarget(gc) + ".scale.z = " + JsBuilder.number(length / BASE_LENGTH) + ";\n");
        gc.appendJs(updateTarget(gc) + ".userData.length = " + JsBuilder.number(length) + ";\n");
    }

    public void setDesignated(String designated, GraphicsContext gc) {
        this.designated = designated;
        gc.appendJs(updateTarget(gc) + ".userData.designated = "
                + (designated == null ? "null" : JsBuilder.string(designated)) + ";\n");
    }

    @Override
    public String emit(JsContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        assignId(ctx, "pickRay");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = \"axt-pick-ray\";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.hand = " + JsBuilder.string(hand) + ";");
        js.line(name + ".userData.length = " + JsBuilder.number(length) + ";");
        js.line(name + ".userData.designated = "
                + (designated == null ? "null" : JsBuilder.string(designated)) + ";");
        js.line(name + ".position.set(" + JsBuilder.number(position().getX()) + ", "
                + JsBuilder.number(position().getY()) + ", " + JsBuilder.number(position().getZ()) + ");");
        js.line(name + ".rotation.set(" + JsBuilder.number(rotation().getX()) + ", "
                + JsBuilder.number(rotation().getY()) + ", " + JsBuilder.number(rotation().getZ()) + ");");
        js.line(name + ".visible = " + JsBuilder.bool(isVisible()) + ";");
        js.line("{");
        js.line("  const rayGeometry = new THREE.BoxGeometry("
                + JsBuilder.number(thickness) + ", " + JsBuilder.number(thickness)
                + ", " + JsBuilder.number(BASE_LENGTH) + ");");
        js.line("  const rayMaterial = new THREE.MeshBasicMaterial({ color: " + color + " });");
        js.line("  const rayMesh = new THREE.Mesh(rayGeometry, rayMaterial);");
        js.line("  rayMesh.position.set(0, 0, " + JsBuilder.number(-BASE_LENGTH / 2) + ");");
        js.line("  " + name + ".add(rayMesh);");
        js.line("}");
        return js.build();
    }

    private static double requirePositive(double value, String name) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(name + " must be finite and > 0");
        }
        return value;
    }

    private static final double BASE_LENGTH = 3.0;
}
