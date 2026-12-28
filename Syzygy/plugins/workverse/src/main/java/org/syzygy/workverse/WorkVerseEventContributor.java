/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.event.AxtEvent;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.core.workverse.VirtualRoom;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseEventContributor implements ContentContributor {

    public static final String TYPE_TELEPORT = "workverse-teleport";
    public static final String TYPE_ADD_TOOL = "workverse-add-tool";
    public static final String TYPE_REMOVE_TOOL = "workverse-remove-tool";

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
            return json(false, "POST required", service);
        }
        try {
            AxtEvent event = AxtEvent.parse(new String(request.body(), StandardCharsets.UTF_8));
            String type = event.type();
            Object rawTarget = event.payload().get("targetRoom");
            String targetRoom = rawTarget == null ? "" : String.valueOf(rawTarget);
            if (TYPE_ADD_TOOL.equals(type) || TYPE_REMOVE_TOOL.equals(type)) {
                Object rawTool = event.payload().get("toolId");
                String toolId = rawTool == null ? "" : String.valueOf(rawTool);
                Object rawRoomId = event.payload().get("roomId");
                if (rawRoomId == null) rawRoomId = targetRoom;
                String roomId = rawRoomId == null || String.valueOf(rawRoomId).isEmpty()
                        ? service.currentRoomId() : String.valueOf(rawRoomId);
                if (TYPE_ADD_TOOL.equals(type)) {
                    service.addTool(roomId, toolId);
                } else {
                    service.removeTool(roomId, toolId);
                }
            } else {
                service.teleport(targetRoom);
            }
            return json(true, null, service);
        } catch (Exception e) {
            return json(false, e.getMessage(), service);
        }
    }

    static String roomsJson(List<VirtualRoom> rooms) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < rooms.size(); i++) {
            if (i > 0) out.append(',');
            VirtualRoom room = rooms.get(i);
            out.append("{\"id\":").append(JsBuilder.string(room.id()))
                    .append(",\"displayName\":").append(JsBuilder.string(room.displayName()))
                    .append('}');
        }
        return out.append(']').toString();
    }

    private static byte[] json(boolean ok, String error, WorkVerseService service) {
        StringBuilder out = new StringBuilder("{\"ok\":").append(JsBuilder.bool(ok));
        if (error != null) out.append(",\"error\":").append(JsBuilder.string(error));
        out.append(",\"currentRoom\":").append(JsBuilder.string(service.currentRoomId()))
                .append(",\"rooms\":").append(roomsJson(service.rooms()))
                .append(",\"availableTools\":").append(WorkVerseServiceImpl.toolsJson(service.availableTools()))
                .append(",\"roomTools\":")
                .append(JsBuilder.stringArray(service.listTools(service.currentRoomId())))
                .append("}\n");
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
}
