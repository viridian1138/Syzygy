/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
import org.syzygy.core.wnf.WnfService;

public final class WnfActivator implements PluginActivator {

    @Override
    public void start(PluginContext context) {
        context.registerService(WnfService.class, new WnfServiceImpl());
    }

    @Override
    public void stop() {
        // no-op
    }
}
