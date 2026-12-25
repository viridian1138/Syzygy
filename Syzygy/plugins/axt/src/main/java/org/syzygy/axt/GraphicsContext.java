/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Objects;

/**
 * Server-side JS emission context for an AXT scene/client session.
 *
 * <p>Unlike the old CodeJ GraphicsContext, this does not assume a single static
 * scene. Callers may emit initial scene construction and later incremental
 * updates (e.g. animation) to the same script buffer or to separate buffers.</p>
 */
public final class GraphicsContext {

    private final JsContext js;
    private final String sceneVar;
    private final String applicationContext;

    public GraphicsContext(JsContext js) {
        this(js, "scene", "app");
    }

    public GraphicsContext(JsContext js, String sceneVar, String applicationContext) {
        this.js = Objects.requireNonNull(js, "js");
        this.sceneVar = JsBuilder.identifier(sceneVar);
        this.applicationContext = Objects.requireNonNull(applicationContext, "applicationContext");
    }

    public JsContext js() {
        return js;
    }

    public String getSceneVar() {
        return sceneVar;
    }

    public String getApplicationContext() {
        return applicationContext;
    }

    public void appendJs(String jsFragment) {
        js.append(jsFragment);
    }

    public String generateNewObjectName(String prefix) {
        return js.nextId(prefix);
    }

    public String script() {
        return js.build();
    }
}
