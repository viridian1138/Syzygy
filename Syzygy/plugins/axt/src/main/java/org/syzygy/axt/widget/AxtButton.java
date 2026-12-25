/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.event.AxtEvent;

/**
 * 3D button built from THREE.js primitives (box + canvas-textured label plane).
 *
 * <p>Emits idle/hover/select/press visual states and posts interaction events to
 * the documented SocketServices POST /axt/event endpoint via AXT.postEvent.</p>
 */
public final class AxtButton extends AxtWidget {

    private String label;
    private double width = 0.8;
    private double height = 0.25;
    private double depth = 0.04;
    private int fontSize = 48;
    private String labelColor = "#ffffff";
    private final Map<AxtButtonState, String> stateColors = new EnumMap<>(AxtButtonState.class);

    public AxtButton(String label) {
        this.label = label == null ? "" : label;
        stateColors.put(AxtButtonState.IDLE, "0x335577");
        stateColors.put(AxtButtonState.HOVER, "0x4488bb");
        stateColors.put(AxtButtonState.SELECT, "0x66aadd");
        stateColors.put(AxtButtonState.PRESS, "0x88ccff");
    }

    public static AxtButton create(GraphicsContext gc, String label) {
        Objects.requireNonNull(gc, "gc");
        AxtButton button = new AxtButton(label);
        button.emitInto(gc);
        return button;
    }

    public String label() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    public double width() { return width; }
    public double height() { return height; }
    public double depth() { return depth; }
    public void setSize(double width, double height, double depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
    }

    public int fontSize() { return fontSize; }
    public void setFontSize(int fontSize) { this.fontSize = fontSize; }

    public String labelColor() { return labelColor; }
    public void setLabelColor(String labelColor) {
        this.labelColor = labelColor == null ? "#ffffff" : labelColor;
    }

    public String stateColor(AxtButtonState state) {
        return stateColors.get(Objects.requireNonNull(state, "state"));
    }

    public void setStateColor(AxtButtonState state, String color) {
        Objects.requireNonNull(state, "state");
        stateColors.put(state, Objects.requireNonNull(color, "color"));
    }

    /** Emits an incremental widget state update without posting a user interaction event. */
    public void setState(AxtButtonState state, GraphicsContext gc) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(gc, "gc");
        gc.appendJs(updateTarget(gc) + ".userData.setState(" + JsBuilder.string(state.id()) + ");\n");
    }

    @Override
    public String emit(JsContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        assignId(ctx, "axtButton");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = " + JsBuilder.string("axt-button") + ";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.text = " + JsBuilder.string(label) + ";");
        js.line(name + ".userData.states = [\"idle\", \"hover\", \"select\", \"press\"];");
        js.line(name + ".userData.stateColors = {");
        AxtButtonState[] states = AxtButtonState.values();
        for (int i = 0; i < states.length; i++) {
            js.line("  " + states[i].id() + ": " + stateColors.get(states[i])
                    + (i + 1 < states.length ? "," : ""));
        }
        js.line("};");
        js.line(name + ".position.set(" + JsBuilder.number(position().getX()) + ", "
                + JsBuilder.number(position().getY()) + ", " + JsBuilder.number(position().getZ()) + ");");
        js.line(name + ".scale.set(" + JsBuilder.number(scale().getX()) + ", "
                + JsBuilder.number(scale().getY()) + ", " + JsBuilder.number(scale().getZ()) + ");");
        js.line("{");
        js.line("  const boxGeometry = new THREE.BoxGeometry("
                + JsBuilder.number(width) + ", " + JsBuilder.number(height) + ", " + JsBuilder.number(depth) + ");");
        js.line("  const boxMaterial = new THREE.MeshPhongMaterial({ color: "
                + stateColors.get(AxtButtonState.IDLE) + ", side: THREE.DoubleSide });");
        js.line("  const boxMesh = new THREE.Mesh(boxGeometry, boxMaterial);");
        js.line("  " + name + ".add(boxMesh);");
        js.line("  " + name + ".userData.setState = function (state) {");
        js.line("    const color = " + name + ".userData.stateColors[state];");
        js.line("    if (color !== undefined) { boxMaterial.color.setHex(color); }");
        js.line("    " + name + ".userData.state = state;");
        js.line("  };");
        js.append(TextPlaneEmitter.emit(name, "buttonLabelMesh", label,
                round(width * 0.9), round(height * 0.7), fontSize, labelColor, round(depth / 2 + 0.001), "  "));
        js.line("}");
        js.line(name + ".userData.state = \"idle\";");
        emitStateListener(js, name, "pointerover", AxtButtonState.HOVER, AxtEvent.TYPE_HOVER);
        emitStateListener(js, name, "pointerout", AxtButtonState.IDLE, AxtEvent.TYPE_IDLE);
        emitStateListener(js, name, "selectstart", AxtButtonState.PRESS, AxtEvent.TYPE_PRESS);
        js.line(name + ".addEventListener(\"selectend\", function () {");
        js.line("  " + name + ".userData.setState(\"select\");");
        js.line("  AXT.postEvent(\"select\", " + JsBuilder.string(name) + ", { state: \"select\" });");
        js.line("  AXT.postEvent(\"click\", " + JsBuilder.string(name) + ", { state: \"select\" });");
        js.line("});");
        return js.build();
    }

    private static double round(double value) {
        return Math.round(value * 1000000.0) / 1000000.0;
    }

    private static void emitStateListener(JsBuilder js, String name, String domEvent,
                                          AxtButtonState state, String eventType) {
        js.line(name + ".addEventListener(" + JsBuilder.string(domEvent) + ", function () {");
        js.line("  " + name + ".userData.setState(" + JsBuilder.string(state.id()) + ");");
        js.line("  AXT.postEvent(" + JsBuilder.string(eventType) + ", " + JsBuilder.string(name)
                + ", { state: " + JsBuilder.string(state.id()) + " });");
        js.line("});");
    }
}
