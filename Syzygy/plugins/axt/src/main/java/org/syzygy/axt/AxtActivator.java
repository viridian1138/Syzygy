/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import org.syzygy.axt.controller.AxtControllerInteraction;
import org.syzygy.axt.event.AxtEventBus;
import org.syzygy.core.axt.AxtService;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class AxtActivator implements PluginActivator {

    @Override
    public void start(PluginContext context) {
        context.registerService(AxtService.class, new AxtServiceImpl());
        context.registerService(AxtEventBus.class, AxtEventBus.global());
        AxtEventBus.global().addHandler(AxtControllerInteraction.global());
    }

    @Override
    public void stop() {
        AxtEventBus.global().removeHandler(AxtControllerInteraction.global());
    }
}
