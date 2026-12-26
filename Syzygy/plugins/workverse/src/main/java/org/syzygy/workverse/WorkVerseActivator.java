/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.List;

import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseActivator implements PluginActivator {

    private final UsageListener roomListener = listener(WorkVersePlugin.ROOM_USAGE_POINT);
    private final UsageListener toolListener = listener(WorkVersePlugin.TOOL_USAGE_POINT);
    private UsageRegistry registry;

    @Override
    public void start(PluginContext context) {
        WorkVerseServiceImpl impl = new WorkVerseServiceImpl();
        context.registerService(WorkVerseService.class, impl);
        WorkVersePlugin.setService(impl);
        registry = context.getUsageRegistry();
        if (registry != null) {
            registry.addUsageListener(WorkVersePlugin.ROOM_USAGE_POINT, roomListener);
            registry.addUsageListener(WorkVersePlugin.TOOL_USAGE_POINT, toolListener);
        }
    }

    @Override
    public void stop() {
        if (registry != null) {
            registry.removeUsageListener(WorkVersePlugin.ROOM_USAGE_POINT, roomListener);
            registry.removeUsageListener(WorkVersePlugin.TOOL_USAGE_POINT, toolListener);
            registry = null;
        }
        WorkVersePlugin.setService(null);
    }

    private static UsageListener listener(String pointId) {
        return new UsageListener() {
            @Override
            public void usagesChanged(String id, List<Usage> current) {
                if (!pointId.equals(id)) return;
            }
        };
    }
}
