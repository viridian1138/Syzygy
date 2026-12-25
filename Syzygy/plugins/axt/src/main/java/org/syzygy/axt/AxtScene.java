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

/**
 * Root scene container. Create a new instance per room/perspective (dynamic),
 * not as a static singleton.
 */
public final class AxtScene {

    private final String appContext;
    private final List<Widget> children = new ArrayList<>();

    public AxtScene() {
        this("app");
    }

    public AxtScene(String appContext) {
        this.appContext = JsBuilder.identifier(Objects.requireNonNull(appContext, "appContext"));
    }

    public AxtScene add(Widget widget) {
        children.add(Objects.requireNonNull(widget, "widget"));
        return this;
    }

    public List<Widget> children() {
        return Collections.unmodifiableList(children);
    }

    public String buildScript() {
        JsContext js = new JsContext();
        begin(js);
        for (Widget child : children) {
            String emitted = child.emit(js);
            if (emitted != null && !emitted.isEmpty()) {
                js.append(emitted);
                if (!emitted.endsWith("\n")) js.line("");
            }
            if (child.elementId() != null) {
                js.line("  scene.add(" + child.elementId() + ");");
            }
        }
        end(js);
        return js.build();
    }

    public GraphicsContext begin(JsContext js) {
        Objects.requireNonNull(js, "js");
        js.line("import * as THREE from " + JsBuilder.string(AxtServiceImpl.THREE_PATH) + ";");
        js.line("import { AXT } from " + JsBuilder.string(AxtServiceImpl.RUNTIME_PATH) + ";");
        js.line("");
        js.line("export function createScene() {");
        js.line("  const ctx = AXT.createScene();");
        js.line("  const scene = ctx.scene;");
        js.line("  const camera = ctx.camera;");
        js.line("  const tmpObj = globalThis.tmpObj || (globalThis.tmpObj = {});");
        js.line("  tmpObj." + appContext + " = tmpObj." + appContext + " || {};");
        return new GraphicsContext(js, "scene", appContext);
    }

    public void end(JsContext js) {
        Objects.requireNonNull(js, "js");
        js.line("  return ctx;");
        js.line("}");
        js.line("export default createScene;");
    }
}
