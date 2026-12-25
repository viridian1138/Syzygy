/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Objects;

/**
 * Java-side descriptor for a browser module import used by emitted scripts.
 */
public final class JsModuleImport {

    private final String moduleSpecifier;
    private final String namespace;

    public JsModuleImport(String moduleSpecifier, String namespace) {
        this.moduleSpecifier = Objects.requireNonNull(moduleSpecifier, "moduleSpecifier");
        this.namespace = JsBuilder.identifier(namespace);
    }

    public String moduleSpecifier() {
        return moduleSpecifier;
    }

    public String namespace() {
        return namespace;
    }

    public String toImportLine() {
        return "import * as " + namespace + " from " + JsBuilder.string(moduleSpecifier) + ";";
    }
}
