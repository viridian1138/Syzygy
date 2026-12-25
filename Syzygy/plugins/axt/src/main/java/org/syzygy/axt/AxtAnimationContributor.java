/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

/**
 * Serves /axt/animation?frame=N: deterministic server-generated animation JS
 * updating the ArtScene orb.
 */
public final class AxtAnimationContributor implements ContentContributor {

    @Override
    public String pathPrefix() {
        return AxtServiceImpl.ANIMATION_PATH;
    }

    @Override
    public String contentType() {
        return "text/javascript; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        Integer frame = AxtSceneContributor.parseFrame(request.query());
        String script = AxtSceneAnimator.frameJs(frame == null ? 0 : frame);
        return script.getBytes(StandardCharsets.UTF_8);
    }
}
