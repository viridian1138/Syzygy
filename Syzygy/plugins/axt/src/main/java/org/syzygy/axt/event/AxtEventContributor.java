/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.event;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.syzygy.axt.AxtServiceImpl;
import org.syzygy.axt.JsBuilder;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

/**
 * SocketServices content endpoint for AXT widget interaction events.
 *
 * <p>Emitted widget JS calls AXT.postEvent(type, target, payload), which sends a
 * JSON POST to this path. The contributor parses the event and dispatches it to
 * registered AxtEventBus handlers.</p>
 */
public final class AxtEventContributor implements ContentContributor {

    private final AxtEventBus bus;

    public AxtEventContributor() {
        this(AxtEventBus.global());
    }

    public AxtEventContributor(AxtEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    @Override
    public String pathPrefix() {
        return AxtServiceImpl.EVENT_PATH;
    }

    @Override
    public String contentType() {
        return "application/json; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        if (!"POST".equalsIgnoreCase(request.method())) {
            return json(false, "POST required", null, null);
        }
        try {
            String body = new String(request.body(), StandardCharsets.UTF_8);
            AxtEvent event = bus.publish(body);
            return json(true, null, event.type(), event.target());
        } catch (Exception e) {
            return json(false, e.getMessage(), null, null);
        }
    }

    private static byte[] json(boolean ok, String error, String type, String target) {
        StringBuilder out = new StringBuilder("{\"ok\":").append(JsBuilder.bool(ok));
        if (error != null) {
            out.append(",\"error\":").append(JsBuilder.string(error));
        }
        if (type != null) {
            out.append(",\"type\":").append(JsBuilder.string(type));
        }
        if (target != null) {
            out.append(",\"target\":").append(JsBuilder.string(target));
        }
        out.append("}\n");
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
}
