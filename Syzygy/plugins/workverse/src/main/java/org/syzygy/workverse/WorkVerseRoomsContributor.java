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
import org.syzygy.core.workverse.VirtualRoom;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseRoomsContributor implements ContentContributor {

    private final WorkVerseService service;

    public WorkVerseRoomsContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseRoomsContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return WorkVerseServiceImpl.ROOMS_PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        VirtualRoom active = service.currentRoom();
        String json = "{\"currentRoom\":" + JsBuilder.string(service.currentRoomId())
                + ",\"currentRoomName\":"
                + JsBuilder.string(active == null ? service.currentRoomId() : active.displayName())
                + ",\"rooms\":" + WorkVerseEventContributor.roomsJson(service.rooms())
                + "}\n";
        return json.getBytes(StandardCharsets.UTF_8);
    }
}
