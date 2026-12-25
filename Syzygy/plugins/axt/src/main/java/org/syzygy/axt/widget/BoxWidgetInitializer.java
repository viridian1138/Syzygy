/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.material.Material;
import org.syzygy.axt.material.MeshPhongMaterial;
import org.syzygy.axt.material.MeshPhongMaterialInitializer;

public final class BoxWidgetInitializer {
    private Material material;
    private Vector3 position;
    private Vector3 length;

    public Vector3 getLength() {
        return length != null ? length.copy() : new Vector3(1.0, 3.0, 1.0);
    }

    public void setLength(Vector3 length) {
        this.length = length == null ? null : length.copy();
    }

    public Vector3 getPosition() {
        return position != null ? position.copy() : new Vector3(0.0, 1.0, -6.5);
    }

    public void setPosition(Vector3 position) {
        this.position = position == null ? null : position.copy();
    }

    public Material getMaterial() {
        return material;
    }

    public Material getMaterial(Object owner, GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        if (material != null) {
            return material;
        }
        MeshPhongMaterial mt = MeshPhongMaterial.create(gc, new MeshPhongMaterialInitializer("0x22ff22"));
        mt.setOwningObject(owner);
        return mt;
    }

    public void setMaterial(Material material) {
        this.material = material;
    }
}
