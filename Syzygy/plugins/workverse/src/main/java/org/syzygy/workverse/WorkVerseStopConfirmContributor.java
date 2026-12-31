/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.workverse.WorkVerseService.StopRequestResult;

public final class WorkVerseStopConfirmContributor implements ContentContributor {

    public static final String PATH = "/workverse/stop/confirm";

    private final WorkVerseService service;

    public WorkVerseStopConfirmContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseStopConfirmContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        if (!"POST".equalsIgnoreCase(request.method())) {
            return WorkVerseStopContributor.json(false, false, null, null, "POST required", null);
        }
        try {
            Map<String, String> q = WorkVerseStopContributor.parseQuery(request.query());
            String pluginId = q.get("plugin");
            String token = q.get("token");
            StopRequestResult result = service.confirmStop(pluginId, token);
            return WorkVerseStopContributor.json(result.allowed, result.verificationRequired,
                    result.pluginId, result.affected, result.message, result.token);
        } catch (Exception e) {
            return WorkVerseStopContributor.json(false, false, null, null, String.valueOf(e.getMessage()), null);
        }
    }
}
