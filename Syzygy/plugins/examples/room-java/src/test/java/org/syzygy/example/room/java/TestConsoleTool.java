/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.example.room.java;

import org.syzygy.axt.AxtScene;
import org.syzygy.workverse.VirtualTool;

public final class TestConsoleTool implements VirtualTool {

    public static final String ID = "tool.console";

    @Override
    public String id() { return ID; }

    @Override
    public String title() { return "Console"; }

    @Override
    public boolean is2D() { return true; }

    @Override
    public void contributeScene(AxtScene roomScene, AxtScene toolScene) {
        roomScene.comment("workverse:test-console-tool");
    }
}
