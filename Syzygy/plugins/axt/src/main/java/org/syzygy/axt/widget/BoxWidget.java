/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.material.Material;

/**
 * AXT box geometric primitive (server-side object that emits THREE.js JS).
 *
 * <p>Patterned after CodeJ's BoxWidget: create emits JS to construct
 * geometry/mesh, and later operations emit incremental JS to mutate the
 * existing scene (position/add/remove/dispose). This supports server-driven
 * animation by emitting updates over time.</p>
 */
public final class BoxWidget extends Widget {

    private final String geometryContext;
    private final String meshContext;
    private Vector3 position;
    private final Material material;

    protected BoxWidget(String geometryContext, String meshContext, Vector3 position, Material material) {
        this.geometryContext = Objects.requireNonNull(geometryContext, "geometryContext");
        this.meshContext = Objects.requireNonNull(meshContext, "meshContext");
        this.position = Objects.requireNonNull(position, "position").copy();
        this.material = Objects.requireNonNull(material, "material");
    }

    public static BoxWidget create(GraphicsContext gc, BoxWidgetInitializer bwi) {
        Objects.requireNonNull(gc, "gc");
        Objects.requireNonNull(bwi, "bwi");

        String geometryLocal = gc.generateNewObjectName("boxGeom");
        String meshLocal = gc.generateNewObjectName("boxMesh");
        String geometryContext = rootObject(gc) + "." + geometryLocal;
        String meshContext = rootObject(gc) + "." + meshLocal;

        Material material = bwi.getMaterial(bwi, gc);
        BoxWidget widget = new BoxWidget(geometryContext, meshContext, bwi.getPosition(), material);

        Vector3 p = widget.getPosition();
        Vector3 l = bwi.getLength();

        gc.appendJs("{\n");
        gc.appendJs("  const " + geometryLocal + " = new THREE.BoxGeometry("
                + JsBuilder.number(l.getX()) + ", "
                + JsBuilder.number(l.getY()) + ", "
                + JsBuilder.number(l.getZ()) + ");\n");
        gc.appendJs("  const " + meshLocal + " = new THREE.Mesh(" + geometryLocal + ", " + widget.material.getMaterialContext() + ");\n");
        gc.appendJs("  " + meshLocal + ".position.set(" + JsBuilder.number(p.getX()) + ", " + JsBuilder.number(p.getY()) + ", " + JsBuilder.number(p.getZ()) + ");\n");
        gc.appendJs("  " + geometryContext + " = " + geometryLocal + ";\n");
        gc.appendJs("  " + meshContext + " = " + meshLocal + ";\n");
        gc.appendJs("}\n");

        if (bwi.getMaterial() == null && widget.material.getOwningObject() == bwi) {
            widget.material.setOwningObject(widget);
        }
        return widget;
    }

    public Vector3 getPosition() {
        return position.copy();
    }

    public void setPosition(Vector3 p, GraphicsContext gc) {
        Objects.requireNonNull(p, "p");
        Objects.requireNonNull(gc, "gc");
        this.position = p.copy();
        gc.appendJs("{\n");
        gc.appendJs("  " + meshContext + ".position.set(" + JsBuilder.number(p.getX()) + ", " + JsBuilder.number(p.getY()) + ", " + JsBuilder.number(p.getZ()) + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public String emit(org.syzygy.axt.JsContext ctx) {
        // BoxWidget is a CodeJ-style imperative primitive created via create(GraphicsContext,...).
        // Incremental updates are emitted via setPosition/addToScene/removeFromScene.
        if (elementId() == null) {
            assignId(meshContext);
        }
        return "";
    }

    @Override
    public void addToScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".add(" + meshContext + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public void removeFromScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  " + gc.getSceneVar() + ".remove(" + meshContext + ");\n");
        gc.appendJs("}\n");
    }

    @Override
    public void dispose(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  if (" + meshContext + ") { " + meshContext + ".geometry.dispose(); }\n");
        gc.appendJs("  if (" + geometryContext + ") { " + geometryContext + ".dispose(); }\n");
        gc.appendJs("  " + meshContext + " = undefined;\n");
        gc.appendJs("  " + geometryContext + " = undefined;\n");
        gc.appendJs("}\n");
        if (material.getOwningObject() == this) {
            material.dispose(gc);
        }
    }

    public String geometryContext() {
        return geometryContext;
    }

    public String meshContext() {
        return meshContext;
    }

    public Material material() {
        return material;
    }

    private static String rootObject(GraphicsContext gc) {
        return "tmpObj." + JsBuilder.identifier(gc.getApplicationContext());
    }
}
