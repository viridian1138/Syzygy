/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.workverse.VirtualTool;

public final class ToolRegistry implements UsageListener, AutoCloseable {

    public static final Comparator<VirtualTool> ORDER =
            Comparator.comparing(VirtualTool::title).thenComparing(VirtualTool::id);

    private final UsageRegistry registry;
    private final List<Runnable> listeners = new ArrayList<>();
    private volatile List<VirtualTool> tools = Collections.emptyList();

    public ToolRegistry(UsageRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.registry.addUsageListener(WorkVersePlugin.TOOL_USAGE_POINT, this);
        usagesChanged(WorkVersePlugin.TOOL_USAGE_POINT,
                this.registry.getUsages(WorkVersePlugin.TOOL_USAGE_POINT));
    }

    public List<VirtualTool> availableTools() {
        return tools;
    }

    public VirtualTool find(String id) {
        for (VirtualTool tool : tools) {
            if (tool.id().equals(id)) {
                return tool;
            }
        }
        return null;
    }

    public void addToolsChangedListener(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeToolsChangedListener(Runnable listener) {
        listeners.remove(listener);
    }

    @Override
    public void usagesChanged(String pointId, List<Usage> current) {
        if (!WorkVersePlugin.TOOL_USAGE_POINT.equals(pointId)) return;
        List<VirtualTool> next = new ArrayList<>();
        for (Usage usage : current == null ? Collections.<Usage>emptyList() : current) {
            try {
                Object instance = registry.instantiate(usage);
                if (instance instanceof VirtualTool) {
                    next.add((VirtualTool) instance);
                } else {
                    System.err.println("[workverse] virtualtool usage " + usage.className()
                            + " does not implement VirtualTool");
                }
            } catch (Exception e) {
                System.err.println("[workverse] failed to instantiate virtualtool usage "
                        + usage.className() + ": " + e.getMessage());
            }
        }
        next.sort(ORDER);
        tools = Collections.unmodifiableList(next);
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    @Override
    public void close() {
        registry.removeUsageListener(WorkVersePlugin.TOOL_USAGE_POINT, this);
        listeners.clear();
    }
}
