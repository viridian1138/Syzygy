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
import org.syzygy.core.workverse.VirtualRoom;

public final class RoomRegistry implements UsageListener, AutoCloseable {

    public static final Comparator<VirtualRoom> ORDER =
            Comparator.comparing(VirtualRoom::displayName).thenComparing(VirtualRoom::id);

    private final UsageRegistry registry;
    private final List<Runnable> listeners = new ArrayList<>();
    private volatile List<VirtualRoom> rooms = Collections.emptyList();

    public RoomRegistry(UsageRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.registry.addUsageListener(WorkVersePlugin.ROOM_USAGE_POINT, this);
        usagesChanged(WorkVersePlugin.ROOM_USAGE_POINT,
                this.registry.getUsages(WorkVersePlugin.ROOM_USAGE_POINT));
    }

    public List<VirtualRoom> rooms() {
        return rooms;
    }

    public VirtualRoom find(String id) {
        for (VirtualRoom room : rooms) {
            if (room.id().equals(id)) {
                return room;
            }
        }
        return null;
    }

    public void addRoomsChangedListener(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void removeRoomsChangedListener(Runnable listener) {
        listeners.remove(listener);
    }

    @Override
    public void usagesChanged(String pointId, List<Usage> current) {
        if (!WorkVersePlugin.ROOM_USAGE_POINT.equals(pointId)) return;
        List<VirtualRoom> next = new ArrayList<>();
        for (Usage usage : current == null ? Collections.<Usage>emptyList() : current) {
            try {
                Object instance = registry.instantiate(usage);
                if (instance instanceof VirtualRoom) {
                    next.add((VirtualRoom) instance);
                } else {
                    System.err.println("[workverse] virtualroom usage " + usage.className()
                            + " does not implement VirtualRoom");
                }
            } catch (Exception e) {
                System.err.println("[workverse] failed to instantiate virtualroom usage "
                        + usage.className() + ": " + e.getMessage());
            }
        }
        next.sort(ORDER);
        rooms = Collections.unmodifiableList(next);
        for (Runnable listener : new ArrayList<>(listeners)) {
            listener.run();
        }
    }

    @Override
    public void close() {
        registry.removeUsageListener(WorkVersePlugin.ROOM_USAGE_POINT, this);
        listeners.clear();
    }
}
