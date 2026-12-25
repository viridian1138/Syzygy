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
 * Simple text label primitive for deterministic layout/scene tests.
 */
public final class LabelWidget extends Widget {

    private String text;
    private String objectContext;

    public LabelWidget(String text) {
        this.text = text == null ? "" : text;
    }

    public String text() { return text; }
    public void setText(String text) { this.text = text == null ? "" : text; }

    public static LabelWidget create(GraphicsContext gc, String text) {
        Objects.requireNonNull(gc, "gc");
        LabelWidget w = new LabelWidget(text);
        String local = gc.generateNewObjectName("label");
        w.objectContext = root(gc) + "." + local;
        w.assignId(w.objectContext);
        gc.appendJs("{\n");
        gc.appendJs("  const " + local + " = new THREE.Group();\n");
        gc.appendJs("  " + local + ".userData.text = " + JsBuilder.string(w.text) + ";\n");
        gc.appendJs("  " + local + ".position.set(" + JsBuilder.number(w.position().getX()) + ", " + JsBuilder.number(w.position().getY()) + ", " + JsBuilder.number(w.position().getZ()) + ");\n");
        gc.appendJs("  " + w.objectContext + " = " + local + ";\n");
        gc.appendJs("}\n");
        return w;
    }

    public String objectContext() { return objectContext; }

    @Override
    public String emit(JsContext ctx) {
        assignId(ctx, "label");
        String name = elementId();
        StringBuilder sb = new StringBuilder();
        sb.append("const ").append(name).append(" = new THREE.Group();\n");
        sb.append(name).append(".userData.text = ").append(JsBuilder.string(text)).append(";\n");
        sb.append(name).append(".position.set(").append(JsBuilder.number(position().getX())).append(", ")
          .append(JsBuilder.number(position().getY())).append(", ").append(JsBuilder.number(position().getZ())).append(");\n");
        objectContext = name;
        return sb.toString();
    }

    @Override
    public void addToScene(GraphicsContext gc) {
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".add(" + objectContext + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public void removeFromScene(GraphicsContext gc) {
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".remove(" + objectContext + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public void dispose(GraphicsContext gc) {
        gc.appendJs("{\n");
        gc.appendJs("  " + objectContext + " = undefined;\n");
        gc.appendJs("}\n");
    }

    private static String root(GraphicsContext gc) {
        return "tmpObj." + JsBuilder.identifier(gc.getApplicationContext());
    }
}
