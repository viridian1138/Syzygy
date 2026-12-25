/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;

/**
 * Container widget backed by a THREE.Group.
 */
public class GroupWidget extends Widget {

    private String groupContext;

    public static GroupWidget create(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        GroupWidget g = new GroupWidget();
        String local = gc.generateNewObjectName("group");
        g.groupContext = root(gc) + "." + local;
        g.assignId(g.groupContext);
        gc.appendJs("{\n");
        gc.appendJs("  const " + local + " = new THREE.Group();\n");
        gc.appendJs("  " + g.groupContext + " = " + local + ";\n");
        gc.appendJs("  " + g.groupContext + ".position.set(" + n(g.position().getX()) + ", " + n(g.position().getY()) + ", " + n(g.position().getZ()) + ");\n");
        gc.appendJs("}\n");
        return g;
    }

    public String groupContext() {
        return groupContext;
    }

    protected void setGroupContext(String groupContext) {
        this.groupContext = groupContext;
        assignId(groupContext);
    }

    public void setPosition(Vector3 p, GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        setPosition(p);
        gc.appendJs("{\n");
        gc.appendJs("  " + groupContext + ".position.set(" + n(position().getX()) + ", " + n(position().getY()) + ", " + n(position().getZ()) + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public String emit(JsContext ctx) {
        assignId(ctx, "group");
        String name = elementId();
        StringBuilder sb = new StringBuilder();
        sb.append("const ").append(name).append(" = new THREE.Group();\n");
        sb.append(name).append(".position.set(").append(n(position().getX())).append(", ").append(n(position().getY())).append(", ").append(n(position().getZ())).append(");\n");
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
        this.groupContext = name;
        return sb.toString();
    }

    @Override
    public void addToScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".add(" + groupContext + ");\n");
        gc.appendJs("}\n");
        for (Widget child : children()) {
            addChildToGroup(gc, child);
        }
    }

    protected void addChildToGroup(GraphicsContext gc, Widget child) {
        if (child instanceof BoxWidget) {
            gc.appendJs("{\n");
            gc.appendJs("  " + groupContext + ".add(" + ((BoxWidget) child).meshContext() + ");\n");
            gc.appendJs("}\n");
        } else if (child instanceof GroupWidget) {
            GroupWidget gw = (GroupWidget) child;
            if (gw.groupContext() != null) {
                gc.appendJs("{\n");
                gc.appendJs("  " + groupContext + ".add(" + gw.groupContext() + ");\n");
                gc.appendJs("}\n");
            } else {
                child.addToScene(gc);
            }
        } else {
            child.addToScene(gc);
        }
    }

    @Override
    public void removeFromScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        for (Widget child : children()) {
            child.removeFromScene(gc);
        }
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".remove(" + groupContext + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public void dispose(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        for (Widget child : children()) {
            child.dispose(gc);
        }
        gc.appendJs("{\n");
        gc.appendJs("  " + groupContext + " = undefined;\n");
        gc.appendJs("}\n");
    }

    protected static String root(GraphicsContext gc) {
        return "tmpObj." + JsBuilder.identifier(gc.getApplicationContext());
    }

    protected static String n(double v) { return JsBuilder.number(v); }
}
