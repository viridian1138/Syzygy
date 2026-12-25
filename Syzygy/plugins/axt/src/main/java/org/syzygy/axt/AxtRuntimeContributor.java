/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.nio.charset.StandardCharsets;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class AxtRuntimeContributor implements ContentContributor {

    @Override
    public String pathPrefix() {
        return AxtServiceImpl.RUNTIME_PATH;
    }

    @Override
    public String contentType() {
        return "text/javascript; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        return new AxtServiceImpl().getRuntimeScript().getBytes(StandardCharsets.UTF_8);
    }
}
