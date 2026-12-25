/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.syzygy.core.json.Json;
import org.syzygy.core.json.JsonException;

/**
 * Interaction event posted by AXT widget JavaScript to POST /axt/event.
 */
public final class AxtEvent {

    public static final String TYPE_IDLE = "idle";
    public static final String TYPE_HOVER = "hover";
    public static final String TYPE_SELECT = "select";
    public static final String TYPE_DESELECT = "deselect";
    public static final String TYPE_PRESS = "press";
    public static final String TYPE_CLICK = "click";
    public static final String TYPE_CONTROLLER_CONNECT = "controller-connect";
    public static final String TYPE_CONTROLLER_DISCONNECT = "controller-disconnect";
    public static final String TYPE_CONTROLLER_MOVE = "controller-move";
    public static final String TYPE_TRIGGER_DOWN = "trigger-down";
    public static final String TYPE_TRIGGER_UP = "trigger-up";
    public static final String TYPE_DESIGNATE = "designate";
    public static final String TYPE_UNDESIGNATE = "undesignate";

    public static final String FIELD_TYPE = "type";
    public static final String FIELD_TARGET = "target";
    public static final String FIELD_PAYLOAD = "payload";

    private final String type;
    private final String target;
    private final Map<String, Object> payload;

    public AxtEvent(String type, String target, Map<String, Object> payload) {
        this.type = Objects.requireNonNull(type, "type");
        this.target = target == null ? "" : target;
        this.payload = payload == null ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }

    public String type() { return type; }
    public String target() { return target; }
    public Map<String, Object> payload() { return payload; }

    public static AxtEvent parse(String json) {
        Map<String, Object> object = Json.parseObject(json);
        Object rawType = object.get(FIELD_TYPE);
        if (!(rawType instanceof String) || ((String) rawType).isEmpty()) {
            throw new JsonException("Missing event 'type'");
        }
        Object rawTarget = object.get(FIELD_TARGET);
        String target = rawTarget == null ? "" : String.valueOf(rawTarget);
        Object rawPayload = object.get(FIELD_PAYLOAD);
        Map<String, Object> payload;
        if (rawPayload == null) {
            payload = Collections.emptyMap();
        } else if (rawPayload instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = (Map<String, Object>) rawPayload;
            payload = map;
        } else {
            throw new JsonException("Event 'payload' must be an object");
        }
        return new AxtEvent((String) rawType, target, payload);
    }
}
