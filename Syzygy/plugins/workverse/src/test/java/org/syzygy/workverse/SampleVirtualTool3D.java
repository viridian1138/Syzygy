/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.AxtScene;
import org.syzygy.core.workverse.VirtualTool;

public final class SampleVirtualTool3D implements VirtualTool {

    public static final String ID = "globe3d";
    public static final String TITLE = "Globe 3D";
    public static final String MARKER = "workverse:tool-content:globe3d";

    @Override
    public String id() { return ID; }

    @Override
    public String title() { return TITLE; }

    @Override
    public boolean is2D() { return false; }

    @Override
    public void contributeScene(AxtScene roomScene, AxtScene toolScene) {
        roomScene.appendJs("  // " + MARKER + "\n");
        roomScene.appendJs("scene.userData.globe3d = { kind: \"workverse-mesh\", is2D: false };\n");
    }
}
