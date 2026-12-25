/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;

/**
 * Base AXT widget/node. Widgets emit THREE.js JavaScript and can also emit
 * incremental update scripts for dynamic scenes.
 */
public abstract class Widget {

    private String id;
    private Widget parent;
    private final List<Widget> children = new ArrayList<>();
    private final Vector3 position = new Vector3(0, 0, 0);
    private final Vector3 rotation = new Vector3(0, 0, 0);
    private final Vector3 scale = new Vector3(1, 1, 1);
    private boolean visible = true;

    public String elementId() {
        return id;
    }

    protected void assignId(JsContext ctx, String prefix) {
        if (id == null) {
            id = ctx.nextId(prefix);
        }
    }

    protected void assignId(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public Widget setElementId(String id) {
        assignId(JsBuilder.identifier(Objects.requireNonNull(id, "id")));
        return this;
    }

    public Widget parent() { return parent; }

    public List<Widget> children() { return Collections.unmodifiableList(children); }

    public void addChild(Widget child) {
        Objects.requireNonNull(child, "child");
        child.parent = this;
        children.add(child);
    }

    public Vector3 position() { return position; }
    public Vector3 rotation() { return rotation; }
    public Vector3 scale() { return scale; }
    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    public void setPosition(Vector3 p) { position.set(p.getX(), p.getY(), p.getZ()); }
    public void setRotation(Vector3 r) { rotation.set(r.getX(), r.getY(), r.getZ()); }
    public void setScale(Vector3 s) { scale.set(s.getX(), s.getY(), s.getZ()); }

    /** Updates the widget position and emits an incremental JS update through the widget. */
    public void setPosition(Vector3 p, GraphicsContext gc) {
        setPosition(p);
        emitTransformUpdate("position", position, gc);
    }

    /** Updates the widget rotation and emits an incremental JS update through the widget. */
    public void setRotation(Vector3 r, GraphicsContext gc) {
        setRotation(r);
        emitTransformUpdate("rotation", rotation, gc);
    }

    /** Updates the widget scale and emits an incremental JS update through the widget. */
    public void setScale(Vector3 s, GraphicsContext gc) {
        setScale(s);
        emitTransformUpdate("scale", scale, gc);
    }

    /** Updates widget visibility and emits an incremental JS update through the widget. */
    public void setVisible(boolean visible, GraphicsContext gc) {
        setVisible(visible);
        gc.appendJs(updateTarget(gc) + ".visible = " + JsBuilder.bool(visible) + ";\n");
    }

    protected String updateTarget(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        if (elementId() == null) {
            throw new IllegalStateException("widget has no elementId; emit it before updating");
        }
        return "tmpObj." + gc.getApplicationContext() + "." + elementId();
    }

    protected void emitTransformUpdate(String property, Vector3 value, GraphicsContext gc) {
        gc.appendJs(updateTarget(gc) + "." + property + ".set("
                + JsBuilder.number(value.getX()) + ", "
                + JsBuilder.number(value.getY()) + ", "
                + JsBuilder.number(value.getZ()) + ");\n");
    }

    /** Emits JS statements for this widget into the context and returns emitted JS. */
    public abstract String emit(JsContext ctx);

    /** Incremental scene operations; default no-op for non-scene primitives. */
    public void addToScene(GraphicsContext gc) { }
    public void removeFromScene(GraphicsContext gc) { }
    public void dispose(GraphicsContext gc) { }
}
