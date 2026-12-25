/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Server-side UI/scene event (inspired by CodeJCore UiEvent/EventHandlerNames).
 */
public final class UiEvent {

    public static final String TYPE_START = "start";
    public static final String TYPE_KEYDOWN = "keydown";
    public static final String TYPE_TIMEOUT = "timeout";
    public static final String TYPE_SOUND_LOADED = "sound";
    public static final String TYPE_FONT_LOADED = "font";
    public static final String TYPE_BOUNDS_GENERATED = "bounds";
    public static final String TYPE_POINTER = "pointer";

    public static final String PROP_EVENT_TYPE = "event";
    public static final String PROP_ARCH_ID = "xid";
    public static final String PROP_ARCH_TIME = "xtime";
    public static final String PROP_KEY_CODE = "keyCode";
    public static final String PROP_TARGET = "target";

    private final Map<String, String> properties;

    public UiEvent(Map<String, String> properties) {
        this.properties = properties == null ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }

    public String getEventType() { return properties.get(PROP_EVENT_TYPE); }
    public String getKeyCode() { return properties.get(PROP_KEY_CODE); }
    public String getTarget() { return properties.get(PROP_TARGET); }
    public String get(String name) { return properties.get(name); }
    public Map<String, String> properties() { return properties; }

    public static UiEvent of(String type, String target, Map<String, String> extra) {
        Objects.requireNonNull(type, "type");
        LinkedHashMap<String, String> p = new LinkedHashMap<>();
        p.put(PROP_EVENT_TYPE, type);
        if (target != null) p.put(PROP_TARGET, target);
        if (extra != null) p.putAll(extra);
        return new UiEvent(p);
    }
}
