/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.AxtScene;
import org.syzygy.axt.JsBuilder;
import org.syzygy.core.workverse.RoomConfig;
import org.syzygy.core.workverse.VirtualRoom;

public final class SecondSampleVirtualRoom implements VirtualRoom {

    public static final String ID = "alpha-a";
    public static final String DISPLAY_NAME = "Alpha A";
    public static final String MARKER = "workverse:room-contribution:alpha-a";

    @Override
    public String id() { return ID; }

    @Override
    public String displayName() { return DISPLAY_NAME; }

    @Override
    public RoomConfig config() { return RoomConfig.DEFAULT; }

    @Override
    public void contributeScene(AxtScene scene) {
        scene.appendJs("  // " + MARKER + "\n");
        scene.appendJs("scene.userData.sampleRoom = " + JsBuilder.string(ID) + ";\n");
    }
}
