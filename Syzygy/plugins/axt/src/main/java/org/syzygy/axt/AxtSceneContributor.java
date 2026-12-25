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
 * Serves /axt/scene: default room scene JS, or an incremental animation frame
 * when ?frame=N is present.
 */
public final class AxtSceneContributor implements ContentContributor {

    private final AxtRoomBuilder builder = new AxtRoomBuilder();

    @Override
    public String pathPrefix() {
        return AxtServiceImpl.SCENE_PATH;
    }

    @Override
    public String contentType() {
        return "text/javascript; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        Integer frame = parseFrame(request.query());
        String script = frame == null ? builder.buildDefaultScene() : AxtSceneAnimator.frameJs(frame);
        return script.getBytes(StandardCharsets.UTF_8);
    }

    public static Integer parseFrame(String query) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        for (String part : query.split("&")) {
            if (part.startsWith("frame=")) {
                try {
                    return Integer.parseInt(part.substring("frame=".length()));
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
