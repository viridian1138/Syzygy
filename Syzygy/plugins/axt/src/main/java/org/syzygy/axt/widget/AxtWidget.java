/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsContext;

/**
 * Base for widgets that emit self-contained THREE.js statements via emit(JsContext).
 */
public abstract class AxtWidget extends Widget {

    public void emitInto(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        String js = emit(gc.js());
        if (js != null && !js.isEmpty()) {
            gc.appendJs(js);
            if (!js.endsWith("\n")) {
                gc.appendJs("\n");
            }
        }
    }

    @Override
    public void addToScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        String name = elementId();
        String app = "tmpObj." + gc.getApplicationContext();
        gc.appendJs(app + " = " + app + " || {};\n");
        gc.appendJs(gc.getSceneVar() + ".add(" + name + ");\n");
        gc.appendJs(app + "." + name + " = " + name + ";\n");
    }

    @Override
    public void removeFromScene(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs(gc.getSceneVar() + ".remove(" + elementId() + ");\n");
    }

    @Override
    public void dispose(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        gc.appendJs("{\n");
        gc.appendJs("  " + elementId() + ".traverse(function (o) {\n");
        gc.appendJs("    if (o.geometry) { o.geometry.dispose(); }\n");
        gc.appendJs("    if (o.material) {\n");
        gc.appendJs("      if (o.material.map) { o.material.map.dispose(); }\n");
        gc.appendJs("      o.material.dispose();\n");
        gc.appendJs("    }\n");
        gc.appendJs("  });\n");
        gc.appendJs("}\n");
    }
}
