/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class ActivatorTool implements PluginActivator {

    @Override
    public void start(PluginContext context) {
        Recording.add("start:Tool");
    }

    @Override
    public void stop() {
        Recording.add("stop:Tool");
    }
}
