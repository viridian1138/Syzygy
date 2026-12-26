/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.workverse;

import java.util.Map;

public interface WorkVerseService {

    String TELEPORT_ROOM_ID = "teleport";

    String currentRoomId();

    void setCurrentRoom(String roomId);

    Map<String, String> rooms();

    Map<String, String> tools();

    void registerRoom(String id, String label);

    void registerTool(String id, String label);

    void teleport(String targetRoomId);

    String assembleScene();
}
