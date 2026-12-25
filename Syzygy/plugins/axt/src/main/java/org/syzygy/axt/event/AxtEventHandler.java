/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.event;

@FunctionalInterface
public interface AxtEventHandler {
    void handle(AxtEvent event);
}
