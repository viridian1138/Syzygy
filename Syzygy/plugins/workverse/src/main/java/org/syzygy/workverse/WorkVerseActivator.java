/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import org.syzygy.axt.controller.AxtControllerInteraction;
import org.syzygy.axt.event.AxtEventBus;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.workverse.WorkVerseService;

public final class WorkVerseActivator implements PluginActivator {

    private UsageRegistry registry;
    private RoomRegistry roomRegistry;
    private ToolRegistry toolRegistry;
    private WorkVerseControllerHandler controllerHandler;

    @Override
    public void start(PluginContext context) {
        WorkVerseServiceImpl impl = new WorkVerseServiceImpl();
        context.registerService(WorkVerseService.class, impl);
        WorkVersePlugin.setService(impl);
        impl.setVoyagerAdmin(context.getVoyagerAdmin());
        registry = context.getUsageRegistry();
        if (registry != null) {
            roomRegistry = new RoomRegistry(registry);
            impl.attachRoomRegistry(roomRegistry);
            toolRegistry = new ToolRegistry(registry);
            impl.attachToolRegistry(toolRegistry);
        }
        AxtControllerInteraction.global().addApplicationContext(WorkVerseServiceImpl.APP_CONTEXT);
        controllerHandler = new WorkVerseControllerHandler(impl);
        AxtEventBus.global().addHandler(controllerHandler);
    }

    @Override
    public void stop() {
        if (controllerHandler != null) {
            AxtEventBus.global().removeHandler(controllerHandler);
            controllerHandler = null;
        }
        AxtControllerInteraction.global().removeApplicationContext(WorkVerseServiceImpl.APP_CONTEXT);
        WorkVerseService service = WorkVersePlugin.service();
        if (service instanceof WorkVerseServiceImpl) {
            ((WorkVerseServiceImpl) service).detachRegistries();
        }
        if (toolRegistry != null) {
            toolRegistry.close();
            toolRegistry = null;
        }
        if (roomRegistry != null) {
            roomRegistry.close();
            roomRegistry = null;
        }
        registry = null;
        WorkVersePlugin.setService(null);
    }
}
