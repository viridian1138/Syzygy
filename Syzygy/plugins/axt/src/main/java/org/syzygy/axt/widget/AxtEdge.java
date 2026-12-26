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

public final class AxtEdge extends AxtWidget {

    private Vector3 start;
    private Vector3 end;
    private String color = "0xffcc44";
    private String sourceId = "";
    private String targetId = "";

    public AxtEdge(Vector3 start, Vector3 end) {
        setEndpoints(start, end);
    }

    public static AxtEdge create(GraphicsContext gc, Vector3 start, Vector3 end,
                                 String color, String sourceId, String targetId) {
        Objects.requireNonNull(gc, "gc");
        AxtEdge edge = new AxtEdge(start, end);
        if (color != null) edge.setColor(color);
        edge.setSourceId(sourceId);
        edge.setTargetId(targetId);
        edge.emitInto(gc);
        return edge;
    }

    public Vector3 start() { return start.copy(); }
    public Vector3 end() { return end.copy(); }
    public void setSourceId(String id) { this.sourceId = id == null ? "" : id; }
    public void setTargetId(String id) { this.targetId = id == null ? "" : id; }
    public void setColor(String color) { this.color = AxtNodePrimitive.validateColor(color); }

    public void setEndpoints(Vector3 start, Vector3 end) {
        this.start = Objects.requireNonNull(start, "start").copy();
        this.end = Objects.requireNonNull(end, "end").copy();
    }

    public void setEndpoints(Vector3 start, Vector3 end, GraphicsContext gc) {
        setEndpoints(start, end);
        Objects.requireNonNull(gc, "gc");
        gc.appendJs(updateTarget(gc) + ".userData.setEndpoints("
                + JsBuilder.number(this.start.getX()) + ", " + JsBuilder.number(this.start.getY()) + ", "
                + JsBuilder.number(this.start.getZ()) + ", "
                + JsBuilder.number(this.end.getX()) + ", " + JsBuilder.number(this.end.getY()) + ", "
                + JsBuilder.number(this.end.getZ()) + ");\n");
    }

    @Override
    public String emit(JsContext ctx) {
        assignId(ctx, "axtEdge");
        String name = elementId();
        JsBuilder js = new JsBuilder();
        js.line("const " + name + " = new THREE.Group();");
        js.line(name + ".userData.kind = " + JsBuilder.string("axt-edge") + ";");
        js.line(name + ".userData.elementId = " + JsBuilder.string(name) + ";");
        js.line(name + ".userData.sourceId = " + JsBuilder.string(sourceId) + ";");
        js.line(name + ".userData.targetId = " + JsBuilder.string(targetId) + ";");
        js.line("{");
        js.line("  const edgeGeometry = new THREE.BufferGeometry();");
        js.line("  edgeGeometry.setFromPoints([");
        js.line("    new THREE.Vector3(" + JsBuilder.number(start.getX()) + ", "
                + JsBuilder.number(start.getY()) + ", " + JsBuilder.number(start.getZ()) + "),");
        js.line("    new THREE.Vector3(" + JsBuilder.number(end.getX()) + ", "
                + JsBuilder.number(end.getY()) + ", " + JsBuilder.number(end.getZ()) + ")");
        js.line("  ]);");
        js.line("  const edgeMaterial = new THREE.LineBasicMaterial({ color: " + color + " });");
        js.line("  const edgeLine = new THREE.Line(edgeGeometry, edgeMaterial);");
        js.line("  " + name + ".add(edgeLine);");
        js.line("  " + name + ".userData.setEndpoints = function (sx, sy, sz, ex, ey, ez) {");
        js.line("    const pos = edgeGeometry.attributes.position;");
        js.line("    pos.setXYZ(0, sx, sy, sz);");
        js.line("    pos.setXYZ(1, ex, ey, ez);");
        js.line("    pos.needsUpdate = true;");
        js.line("    edgeGeometry.computeBoundingSphere();");
        js.line("  };");
        js.line("}");
        return js.build();
    }
}
