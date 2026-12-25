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
 * Oriented box widget representing an XR hand controller in the virtual world.
 *
 * <p>Patterned after CodeJ BoxWidget: server-side position/rotation/visibility
 * updates emit incremental JS targeting tmpObj.&lt;appContext&gt;.&lt;elementId&gt;.</p>
 */
public final class ControllerVisual extends AxtWidget {

    private final String hand;
    private double size = 0.1;
    private String color;
    private boolean connected;

    public ControllerVisual(String hand) {
        this.hand = hand == null ? "left" : hand;
        this.color = "left".equals(this.hand) ? "0xff4444" : "0x44ff44";
        setVisible(false);
    }

    public static ControllerVisual create(GraphicsContext gc, String hand) {
        Objects.requireNonNull(gc, "gc");
        ControllerVisual visual = new ControllerVisual(hand);
        visual.emitInto(gc);
        return visual;
    }

    public String hand() { return hand; }
    public double size() { return size; }
    public String color() { return color; }
    public boolean isConnected() { return connected; }

    public void setSize(double size) {
        if (!Double.isFinite(size) || size <= 0) {
            throw new IllegalArgumentException("size must be finite and > 0");
        }
        this.size = size;
    }

    public void setColor(String color) {
        this.color = Objects.requireNonNull(color, "color");
    }

    public void setConnected(boolean connected, GraphicsContext gc) {
        this.connected = connected;
        setVisible(connected, gc);
    }

    @Override
    public String emit(JsContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        assignId(ctx, "controller");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = \"axt-controller\";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.hand = " + JsBuilder.string(hand) + ";");
        js.line(name + ".userData.connected = " + JsBuilder.bool(connected) + ";");
        js.line(name + ".position.set(" + JsBuilder.number(position().getX()) + ", "
                + JsBuilder.number(position().getY()) + ", " + JsBuilder.number(position().getZ()) + ");");
        js.line(name + ".rotation.set(" + JsBuilder.number(rotation().getX()) + ", "
                + JsBuilder.number(rotation().getY()) + ", " + JsBuilder.number(rotation().getZ()) + ");");
        js.line(name + ".visible = " + JsBuilder.bool(isVisible()) + ";");
        js.line("{");
        js.line("  const controllerGeometry = new THREE.BoxGeometry("
                + JsBuilder.number(size) + ", " + JsBuilder.number(size) + ", " + JsBuilder.number(size) + ");");
        js.line("  const controllerMaterial = new THREE.MeshPhongMaterial({ color: " + color + " });");
        js.line("  const controllerMesh = new THREE.Mesh(controllerGeometry, controllerMaterial);");
        js.line("  controllerMesh.position.set(0, 0, 0.1);");
        js.line("  " + name + ".add(controllerMesh);");
        js.line("}");
        return js.build();
    }
}
