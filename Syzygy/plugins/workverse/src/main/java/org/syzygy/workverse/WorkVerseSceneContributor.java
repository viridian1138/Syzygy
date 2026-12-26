/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseSceneContributor implements ContentContributor {

    private final WorkVerseService service;

    public WorkVerseSceneContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseSceneContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return WorkVerseServiceImpl.SCENE_PATH; }

    @Override
    public String contentType() { return "text/javascript; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        return service.assembleScene().getBytes(StandardCharsets.UTF_8);
    }
}
