/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.AxtScene;

public interface VirtualTool {

    String id();

    String title();

    boolean is2D();

    void contributeScene(AxtScene roomScene, AxtScene toolScene);
}
