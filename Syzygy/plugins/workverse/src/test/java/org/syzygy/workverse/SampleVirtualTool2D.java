/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.AxtScene;
import org.syzygy.core.workverse.VirtualTool;

public final class SampleVirtualTool2D implements VirtualTool {

    public static final String ID = "notes2d";
    public static final String TITLE = "Notes 2D";
    public static final String MARKER = "workverse:tool-content:notes2d";

    @Override
    public String id() { return ID; }

    @Override
    public String title() { return TITLE; }

    @Override
    public boolean is2D() { return true; }

    @Override
    public void contributeScene(AxtScene roomScene, AxtScene toolScene) {
        toolScene.appendJs("  // " + MARKER + "\n");
        toolScene.appendJs("scene.userData.notes2d = { kind: \"workverse-panel\", is2D: true };\n");
    }
}
