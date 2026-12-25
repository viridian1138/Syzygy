/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
public final class ActivatorBoom implements PluginActivator {
    public void start(PluginContext ctx) { Recording.add("start:C"); throw new RuntimeException("boom"); }
    public void stop() { Recording.add("stop:C"); }
}
