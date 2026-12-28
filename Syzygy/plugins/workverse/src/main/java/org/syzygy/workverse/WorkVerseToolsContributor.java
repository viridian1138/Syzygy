/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseToolsContributor implements ContentContributor {

    private final WorkVerseService service;

    public WorkVerseToolsContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseToolsContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return WorkVerseServiceImpl.TOOLS_PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        String json = "{\"currentRoom\":" + JsBuilder.string(service.currentRoomId())
                + ",\"availableTools\":"
                + WorkVerseServiceImpl.toolsJson(service.availableTools())
                + ",\"roomTools\":" + JsBuilder.stringArray(service.listTools(service.currentRoomId()))
                + "}\n";
        return json.getBytes(StandardCharsets.UTF_8);
    }
}
