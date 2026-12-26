/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class WnfSceneContributor implements ContentContributor {

    private final WnfInteractionBridge bridge;

    public WnfSceneContributor() {
        this(WnfInteractionBridge.global());
    }

    public WnfSceneContributor(WnfInteractionBridge bridge) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
    }

    @Override
    public String pathPrefix() { return WnfAxtRenderer.SCENE_PATH; }

    @Override
    public String contentType() { return "text/javascript; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        if (!"GET".equalsIgnoreCase(request.method())) {
            return "export default function () {}\n".getBytes(StandardCharsets.UTF_8);
        }
        return bridge.render().getBytes(StandardCharsets.UTF_8);
    }
}
