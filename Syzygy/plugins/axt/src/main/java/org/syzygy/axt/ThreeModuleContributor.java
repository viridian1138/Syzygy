/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.io.IOException;
import java.io.InputStream;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class ThreeModuleContributor implements ContentContributor {

    @Override
    public String pathPrefix() {
        return AxtServiceImpl.THREE_PATH;
    }

    @Override
    public String contentType() {
        return "text/javascript; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        try (InputStream in = ThreeModuleContributor.class.getResourceAsStream("/three.module.js")) {
            if (in == null) {
                throw new IOException("Missing bundled resource: /three.module.js");
            }
            return in.readAllBytes();
        }
    }
}
