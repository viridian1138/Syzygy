/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.example.room.java;

import java.util.List;
import java.util.Map;

import org.syzygy.axt.AxtScene;
import org.syzygy.workverse.RoomConfig;
import org.syzygy.workverse.VirtualRoom;

public final class JavaRoom implements VirtualRoom {

    public static final String ID = "room.java";
    public static final String DISPLAY_NAME = "Java";
    public static final String MARKER = "workverse:room-contribution:room.java";
    public static final String MARKER_FLOOR = "workverse:java-room:floor";
    public static final String MARKER_DESK = "workverse:java-room:desk";
    public static final List<String> DEFAULT_TOOL_IDS = List.of(
            "tool.navigator", "tool.projectexplorer", "tool.errorlog", "tool.console");

    @Override
    public String id() { return ID; }

    @Override
    public String displayName() { return DISPLAY_NAME; }

    @Override
    public RoomConfig config() { return new RoomConfig(true, true); }

    @Override
    public List<String> defaultToolIds() { return DEFAULT_TOOL_IDS; }

    @Override
    public void contributeScene(AxtScene scene) {
        scene.comment(MARKER);
        scene.comment(MARKER_FLOOR);
        scene.sceneObject("javaRoomFloor", "workverse-room-floor", Map.of("roomId", ID));
        scene.comment(MARKER_DESK);
        scene.sceneObject("javaRoomDesk", "workverse-room-desk", Map.of("roomId", ID));
    }
}
