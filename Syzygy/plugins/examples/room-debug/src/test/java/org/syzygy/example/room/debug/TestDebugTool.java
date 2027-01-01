/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.example.room.debug;

import org.syzygy.axt.AxtScene;
import org.syzygy.workverse.VirtualTool;

public final class TestDebugTool implements VirtualTool {

    public static final String ID = "tool.debug";

    @Override
    public String id() { return ID; }

    @Override
    public String title() { return "Debug"; }

    @Override
    public boolean is2D() { return true; }

    @Override
    public void contributeScene(AxtScene roomScene, AxtScene toolScene) {
        roomScene.comment("workverse:test-debug-tool");
    }
}
