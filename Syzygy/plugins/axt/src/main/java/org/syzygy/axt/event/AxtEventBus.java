/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side dispatch for interaction events received at POST /axt/event.
 */
public class AxtEventBus {

    private static final AxtEventBus GLOBAL = new AxtEventBus();

    private final List<AxtEventHandler> handlers = new CopyOnWriteArrayList<>();

    public static AxtEventBus global() {
        return GLOBAL;
    }

    public void addHandler(AxtEventHandler handler) {
        handlers.add(Objects.requireNonNull(handler, "handler"));
    }

    public void removeHandler(AxtEventHandler handler) {
        handlers.remove(Objects.requireNonNull(handler, "handler"));
    }

    public AxtEvent publish(String json) {
        return publish(AxtEvent.parse(json));
    }

    public AxtEvent publish(AxtEvent event) {
        Objects.requireNonNull(event, "event");
        for (AxtEventHandler handler : handlers) {
            handler.handle(event);
        }
        return event;
    }
}
