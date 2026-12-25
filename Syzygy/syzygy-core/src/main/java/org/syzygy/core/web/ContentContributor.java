/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.web;

import java.io.IOException;

public interface ContentContributor {
    String pathPrefix();

    default String contentType() {
        return "text/javascript; charset=utf-8";
    }

    default int priority() {
        return 0;
    }

    byte[] handle(HttpRequestInfo request) throws IOException;
}
