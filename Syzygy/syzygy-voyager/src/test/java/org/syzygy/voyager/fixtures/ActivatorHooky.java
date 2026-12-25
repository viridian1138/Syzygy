/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class ActivatorHooky implements PluginActivator {

    @Override
    public void start(PluginContext context) {
        context.registerPreStopHook(id -> Recording.add("ctx-hook:" + id));
        Recording.add("start:Hooky");
    }

    @Override
    public void stop() {
        Recording.add("stop:Hooky");
    }
}
