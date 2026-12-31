/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.List;

import org.syzygy.axt.AxtScene;

public interface VirtualRoom {

    String id();

    String displayName();

    RoomConfig config();

    default List<String> defaultToolIds() { return List.of(); }

    void contributeScene(AxtScene scene);
}
