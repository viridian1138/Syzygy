/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.workverse;

import org.syzygy.axt.AxtScene;

public interface VirtualRoom {

    String id();

    String displayName();

    RoomConfig config();

    void contributeScene(AxtScene scene);
}
