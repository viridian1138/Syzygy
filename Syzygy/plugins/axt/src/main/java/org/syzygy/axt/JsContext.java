/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Objects;

/**
 * Emission context for AXT-generated JavaScript.
 *
 * <p>Holds an append-only script buffer and allocates deterministic object ids.
 * A context can be used for initial scene construction and/or incremental update
 * scripts (e.g. server-side animation) by emitting statements that reference
 * previously created object names.</p>
 */
public final class JsContext {

    private final StringBuilder out = new StringBuilder();
    private int nextId = 1;

    public String nextId(String prefix) {
        String p = (prefix == null || prefix.isBlank()) ? "obj" : prefix;
        return JsBuilder.identifier(p + "_" + nextId++);
    }

    public JsContext line(String text) {
        out.append(text).append('\n');
        return this;
    }

    public JsContext append(String text) {
        out.append(Objects.requireNonNull(text, "text"));
        return this;
    }

    public JsContext openBlock() {
        out.append("{\n");
        return this;
    }

    public JsContext closeBlock() {
        out.append("}\n");
        return this;
    }

    public String build() {
        return out.toString();
    }

    public boolean isEmpty() {
        return out.length() == 0;
    }
}
