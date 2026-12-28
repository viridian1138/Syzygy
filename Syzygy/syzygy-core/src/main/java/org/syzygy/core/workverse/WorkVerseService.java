/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.workverse;

import java.util.List;
import java.util.Map;

public interface WorkVerseService {

    String TELEPORT_ROOM_ID = "teleport";

    String currentRoomId();

    VirtualRoom currentRoom();

    void setCurrentRoom(String roomId);

    List<VirtualRoom> rooms();

    Map<String, String> tools();

    List<VirtualTool> availableTools();

    List<String> listTools(String roomId);

    void addTool(String roomId, String toolId);

    void removeTool(String roomId, String toolId);

    void registerRoom(String id, String label);

    void registerTool(String id, String label);

    void teleport(String targetRoomId);

    String assembleScene();
}
