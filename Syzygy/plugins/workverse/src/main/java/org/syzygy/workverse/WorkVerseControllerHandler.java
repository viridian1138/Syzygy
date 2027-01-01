/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.Objects;

import org.syzygy.axt.event.AxtEvent;
import org.syzygy.axt.event.AxtEventHandler;

public final class WorkVerseControllerHandler implements AxtEventHandler {

    private final WorkVerseService service;

    public WorkVerseControllerHandler(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public void handle(AxtEvent event) {
        if (!AxtEvent.TYPE_CLICK.equals(event.type())) {
            return;
        }
        if (!WorkVerseServiceImpl.TELEPORT_BUTTON_ID.equals(event.target())) {
            return;
        }
        if (!event.payload().containsKey("button")) {
            return;
        }
        service.teleport(WorkVerseService.TELEPORT_ROOM_ID);
    }
}
