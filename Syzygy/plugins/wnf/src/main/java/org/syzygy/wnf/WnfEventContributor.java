/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.event.AxtEvent;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class WnfEventContributor implements ContentContributor {

    private final WnfInteractionBridge bridge;

    public WnfEventContributor() {
        this(WnfInteractionBridge.global());
    }

    public WnfEventContributor(WnfInteractionBridge bridge) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
    }

    @Override
    public String pathPrefix() { return WnfAxtRenderer.EVENT_PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        if (!"POST".equalsIgnoreCase(request.method())) {
            return json(false, "POST required", null, null, null, null);
        }
        try {
            AxtEvent event = AxtEvent.parse(new String(request.body(), StandardCharsets.UTF_8));
            bridge.handle(event);
            String nodeId = bridge.dragController().isActive()
                    ? bridge.dragController().activeNode().id()
                    : bridge.designatedNodeId();
            String posJson = "null";
            if (nodeId != null && bridge.graph().node(nodeId) != null) {
                Node node = bridge.graph().node(nodeId);
                posJson = "[" + JsBuilder.number(node.position().x()) + ", "
                        + JsBuilder.number(node.position().y()) + ", "
                        + JsBuilder.number(node.position().z()) + "]";
            }
            return json(true, null, event.type(), event.target(), nodeId, posJson);
        } catch (Exception e) {
            return json(false, e.getMessage(), null, null, null, null);
        }
    }

    private byte[] json(boolean ok, String error, String type, String target,
                        String nodeId, String positionJson) {
        StringBuilder out = new StringBuilder("{\"ok\":").append(JsBuilder.bool(ok));
        if (error != null) out.append(",\"error\":").append(JsBuilder.string(error));
        if (type != null) out.append(",\"type\":").append(JsBuilder.string(type));
        if (target != null) out.append(",\"target\":").append(JsBuilder.string(target));
        if (nodeId != null) out.append(",\"nodeId\":").append(JsBuilder.string(nodeId));
        out.append(",\"position\":").append(positionJson);
        out.append(",\"selected\":[");
        if (ok) {
            List<String> selected = bridge.selection().selectedIds();
            for (int i = 0; i < selected.size(); i++) {
                if (i > 0) out.append(", ");
                out.append(JsBuilder.string(selected.get(i)));
            }
        }
        out.append("]}\n");
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
}
