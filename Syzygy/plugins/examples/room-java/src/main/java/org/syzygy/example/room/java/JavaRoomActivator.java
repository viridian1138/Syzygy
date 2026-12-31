/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.example.room.java;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class JavaRoomActivator implements PluginActivator {

    private JavaRoom room;

    @Override
    public void start(PluginContext context) {
        room = new JavaRoom();
        context.registerService(JavaRoom.class, room);
    }

    @Override
    public void stop() {
        room = null;
    }
}
