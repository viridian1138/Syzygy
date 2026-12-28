/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.AxtScene;
import org.syzygy.axt.JsBuilder;
import org.syzygy.core.workverse.RoomConfig;
import org.syzygy.core.workverse.VirtualRoom;

public final class SampleVirtualRoom implements VirtualRoom {

    public static final String ID = "studio-b";
    public static final String DISPLAY_NAME = "Studio B";
    public static final String MARKER = "workverse:room-contribution:studio-b";

    @Override
    public String id() { return ID; }

    @Override
    public String displayName() { return DISPLAY_NAME; }

    @Override
    public RoomConfig config() { return new RoomConfig(true, true); }

    @Override
    public void contributeScene(AxtScene scene) {
        scene.appendJs("  // " + MARKER + "\n");
        scene.appendJs("scene.userData.sampleRoom = " + JsBuilder.string(ID) + ";\n");
    }
}
