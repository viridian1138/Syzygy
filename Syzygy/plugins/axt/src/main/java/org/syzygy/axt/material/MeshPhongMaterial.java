/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.material;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;

public final class MeshPhongMaterial extends Material {

    private final String materialContext;

    protected MeshPhongMaterial(String materialContext) {
        this.materialContext = Objects.requireNonNull(materialContext, "materialContext");
    }

    @Override
    public String getMaterialContext() {
        return materialContext;
    }

    public static MeshPhongMaterial create(GraphicsContext gc, MeshPhongMaterialInitializer init) {
        Objects.requireNonNull(gc, "gc");
        Objects.requireNonNull(init, "init");
        String materialContext = gc.generateNewObjectName("material");
        String color = normalizeColor(init.getColor());
        gc.appendJs("{\n");
        gc.appendJs("  const " + materialContext + " = new THREE.MeshPhongMaterial({\n");
        gc.appendJs("    color: " + color + ",\n");
        gc.appendJs("    side: THREE.DoubleSide\n");
        gc.appendJs("  });\n");
        gc.appendJs("  " + rootObject(gc) + "." + materialContext + " = " + materialContext + ";\n");
        gc.appendJs("}\n");
        return new MeshPhongMaterial(rootObject(gc) + "." + materialContext);
    }

    @Override
    public void dispose(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  if (" + materialContext + ") { " + materialContext + ".dispose(); }\n");
        gc.appendJs("  " + materialContext + " = undefined;\n");
        gc.appendJs("}\n");
    }

    static String normalizeColor(String color) {
        if (color == null || color.isBlank()) {
            return "0xffffff";
        }
        String c = color.trim();
        // allow 0xRRGGBB, #RRGGBB, or numeric/string literals as-is where safe
        if (c.startsWith("0x") || c.startsWith("0X")) {
            return c;
        }
        if (c.startsWith("#")) {
            return "0x" + c.substring(1);
        }
        if (c.matches("[0-9]+")) {
            return c;
        }
        return JsBuilder.string(c);
    }

    private static String rootObject(GraphicsContext gc) {
        return "tmpObj." + JsBuilder.identifier(gc.getApplicationContext());
    }
}
