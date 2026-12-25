/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
public final class ActivatorB implements PluginActivator {
    public void start(PluginContext ctx) {
        Recording.add("start:B");
        ServiceA a = ctx.getService(ServiceA.class);
        Recording.add("B.sawA=" + (a == null ? "null" : a.name()));
    }
    public void stop() { Recording.add("stop:B"); }
}
