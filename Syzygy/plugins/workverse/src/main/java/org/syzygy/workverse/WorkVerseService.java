/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.List;
import java.util.Map;

public interface WorkVerseService {

    String TELEPORT_ROOM_ID = "teleport";

    final class StopRequestResult {
        public final boolean allowed;
        public final boolean verificationRequired;
        public final String pluginId;
        public final List<String> affected;
        public final String message;
        public final String token;

        public StopRequestResult(boolean allowed, boolean verificationRequired, String pluginId,
                                 List<String> affected, String message, String token) {
            this.allowed = allowed;
            this.verificationRequired = verificationRequired;
            this.pluginId = pluginId;
            this.affected = affected == null ? List.of() : List.copyOf(affected);
            this.message = message;
            this.token = token;
        }
    }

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

    StopRequestResult userRequestStop(String pluginId);

    StopRequestResult confirmStop(String pluginId, String token);
}
