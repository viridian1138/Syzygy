/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
public final class ActivatorA implements PluginActivator {
    public void start(PluginContext ctx) { Recording.add("start:A"); ctx.registerService(ServiceA.class, new ServiceAImpl()); }
    public void stop() { Recording.add("stop:A"); }
}
