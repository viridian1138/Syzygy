/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

/**
 * Serves /axt/controller-update: incremental JS from server-side controller
 * movement, pick-ray updates, designation, and trigger interactions.
 */
public final class AxtControllerUpdateContributor implements ContentContributor {

    public static final String PATH = "/axt/controller-update";

    @Override
    public String pathPrefix() {
        return PATH;
    }

    @Override
    public String contentType() {
        return "text/javascript; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        return AxtControllerInteraction.global().drainUpdates().getBytes(StandardCharsets.UTF_8);
    }
}
