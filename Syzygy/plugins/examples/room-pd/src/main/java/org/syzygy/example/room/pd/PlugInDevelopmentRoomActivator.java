/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.example.room.pd;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class PlugInDevelopmentRoomActivator implements PluginActivator {

    private PlugInDevelopmentRoom room;

    @Override
    public void start(PluginContext context) {
        room = new PlugInDevelopmentRoom();
        context.registerService(PlugInDevelopmentRoom.class, room);
    }

    @Override
    public void stop() {
        room = null;
    }
}
