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
 * Text rendered on a THREE.js plane with a canvas-generated texture.
 */
public class AxtLabel extends AxtWidget {

    private String text;
    private double width = 1.0;
    private double height = 0.25;
    private int fontSize = 48;
    private String color = "#ffffff";

    public AxtLabel(String text) {
        this.text = text == null ? "" : text;
    }

    public static AxtLabel create(GraphicsContext gc, String text) {
        Objects.requireNonNull(gc, "gc");
        AxtLabel label = new AxtLabel(text);
        label.emitInto(gc);
        return label;
    }

    public String text() { return text; }
    public void setText(String text) { this.text = text == null ? "" : text; }

    public double width() { return width; }
    public void setWidth(double width) { this.width = width; }

    public double height() { return height; }
    public void setHeight(double height) { this.height = height; }

    public int fontSize() { return fontSize; }
    public void setFontSize(int fontSize) { this.fontSize = fontSize; }

    public String color() { return color; }
    public void setColor(String color) { this.color = color == null ? "#ffffff" : color; }

    @Override
    public String emit(JsContext ctx) {
        Objects.requireNonNull(ctx, "ctx");
        assignId(ctx, idPrefix());
        String name = elementId();
        JsBuilder js = new JsBuilder();
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = " + JsBuilder.string(kind()) + ";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.text = " + JsBuilder.string(text) + ";");
        js.line(name + ".position.set(" + JsBuilder.number(position().getX()) + ", "
                + JsBuilder.number(position().getY()) + ", " + JsBuilder.number(position().getZ()) + ");");
        js.line(name + ".scale.set(" + JsBuilder.number(scale().getX()) + ", "
                + JsBuilder.number(scale().getY()) + ", " + JsBuilder.number(scale().getZ()) + ");");
        js.append(TextPlaneEmitter.emit(name, "textMesh", text, width, height, fontSize, color, 0.0, ""));
        return js.build();
    }

    protected String idPrefix() {
        return "axtLabel";
    }

    protected String kind() {
        return "axt-label";
    }
}
