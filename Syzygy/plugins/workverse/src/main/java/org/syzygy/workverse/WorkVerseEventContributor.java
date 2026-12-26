/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.event.AxtEvent;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseEventContributor implements ContentContributor {

    public static final String TYPE_TELEPORT = "workverse-teleport";

    private final WorkVerseService service;

    public WorkVerseEventContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseEventContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return WorkVerseServiceImpl.EVENT_PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        if (!"POST".equalsIgnoreCase(request.method())) {
            return json(false, "POST required", null);
        }
        try {
            AxtEvent event = AxtEvent.parse(new String(request.body(), StandardCharsets.UTF_8));
            Object raw = event.payload().get("targetRoom");
            service.teleport(raw == null ? "" : String.valueOf(raw));
            return json(true, null, service.currentRoomId());
        } catch (Exception e) {
            return json(false, e.getMessage(), null);
        }
    }

    private static byte[] json(boolean ok, String error, String currentRoom) {
        StringBuilder out = new StringBuilder("{\"ok\":").append(JsBuilder.bool(ok));
        if (error != null) out.append(",\"error\":").append(JsBuilder.string(error));
        if (currentRoom != null) out.append(",\"currentRoom\":").append(JsBuilder.string(currentRoom));
        out.append("}\n");
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
}
