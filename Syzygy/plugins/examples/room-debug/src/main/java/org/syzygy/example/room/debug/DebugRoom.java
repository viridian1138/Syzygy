/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.example.room.debug;

import java.util.List;
import java.util.Map;

import org.syzygy.axt.AxtScene;
import org.syzygy.workverse.RoomConfig;
import org.syzygy.workverse.VirtualRoom;

public final class DebugRoom implements VirtualRoom {

    public static final String ID = "room.debug";
    public static final String DISPLAY_NAME = "Debug";
    public static final String MARKER = "workverse:room-contribution:room.debug";
    public static final String MARKER_FLOOR = "workverse:debug-room:floor";
    public static final String MARKER_LAYOUT = "workverse:debug-room:layout";
    public static final List<String> DEFAULT_TOOL_IDS = List.of(
            "tool.debug", "tool.breakpoints", "tool.console", "tool.callhierarchy");

    @Override
    public String id() { return ID; }

    @Override
    public String displayName() { return DISPLAY_NAME; }

    @Override
    public RoomConfig config() { return new RoomConfig(true, false); }

    @Override
    public List<String> defaultToolIds() { return DEFAULT_TOOL_IDS; }

    @Override
    public void contributeScene(AxtScene scene) {
        scene.comment(MARKER);
        scene.comment(MARKER_FLOOR);
        scene.sceneObject("debugRoomFloor", "workverse-room-floor", Map.of("roomId", ID));
        scene.comment(MARKER_LAYOUT);
        scene.sceneObject("debugRoomLayout", "workverse-room-layout", Map.of("roomId", ID));
    }
}
