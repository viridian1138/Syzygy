/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.syzygy.axt.widget.Widget;

public final class AxtScene {

    public static final String THREE_PATH = "/axt/three.module.js";
    public static final String RUNTIME_PATH = "/axt/axt-runtime.js";

    private final String appContext;
    private final List<Widget> children = new ArrayList<>();
    private final List<String> extraJs = new ArrayList<>();
    private JsContext js;
    private GraphicsContext graphics;

    public AxtScene() {
        this("app");
    }

    public AxtScene(String appContext) {
        this.appContext = JsBuilder.identifier(Objects.requireNonNull(appContext, "appContext"));
    }

    public String appContext() { return appContext; }

    public JsContext js() { return js; }

    public AxtScene add(Widget widget) {
        children.add(Objects.requireNonNull(widget, "widget"));
        return this;
    }

    public AxtScene appendJs(String statements) {
        extraJs.add(Objects.requireNonNull(statements, "statements"));
        return this;
    }

    public GraphicsContext graphics() {
        if (graphics == null) {
            begin(new JsContext());
        }
        return graphics;
    }

    public List<Widget> children() {
        return Collections.unmodifiableList(children);
    }

    public String buildScript() {
        GraphicsContext gc = graphics();
        emitInto(gc);
        end(gc.js());
        return gc.js().build();
    }

    public void emitInto(GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        JsContext ctx = gc.js();
        for (String fragment : extraJs) {
            gc.appendJs(fragment);
            if (!fragment.endsWith("\n")) gc.appendJs("\n");
        }
        for (Widget child : children) {
            String emitted = child.emit(ctx);
            if (emitted != null && !emitted.isEmpty()) {
                gc.appendJs(emitted);
                if (!emitted.endsWith("\n")) gc.appendJs("\n");
            }
            if (child.elementId() != null) {
                gc.appendJs("  scene.add(" + child.elementId() + ");\n");
            }
        }
    }

    public GraphicsContext begin(JsContext js) {
        Objects.requireNonNull(js, "js");
        this.js = js;
        js.line("import * as THREE from " + JsBuilder.string(THREE_PATH) + ";");
        js.line("import { AXT } from " + JsBuilder.string(RUNTIME_PATH) + ";");
        js.line("");
        js.line("export function createScene() {");
        js.line("  const ctx = AXT.createScene();");
        js.line("  const scene = ctx.scene;");
        js.line("  const camera = ctx.camera;");
        js.line("  const tmpObj = globalThis.tmpObj || (globalThis.tmpObj = {});");
        js.line("  tmpObj." + appContext + " = tmpObj." + appContext + " || {};");
        this.graphics = new GraphicsContext(js, "scene", appContext);
        return this.graphics;
    }

    public void end(JsContext js) {
        Objects.requireNonNull(js, "js");
        js.line("  return ctx;");
        js.line("}");
        js.line("export default createScene;");
    }
}
