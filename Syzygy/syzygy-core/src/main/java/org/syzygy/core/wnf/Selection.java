/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/** Deterministic node-id selection set. */
public final class Selection {
    private final LinkedHashSet<String> ids = new LinkedHashSet<>();

    public void select(String nodeId) {
        ids.clear();
        ids.add(require(nodeId));
    }

    public void toggle(String nodeId) {
        String id = require(nodeId);
        if (!ids.remove(id)) {
            ids.add(id);
        }
    }

    public void add(String nodeId) {
        ids.add(require(nodeId));
    }

    public void remove(String nodeId) {
        ids.remove(require(nodeId));
    }

    public void clear() {
        ids.clear();
    }

    public boolean isSelected(String nodeId) {
        return ids.contains(require(nodeId));
    }

    public List<String> selectedIds() {
        ArrayList<String> out = new ArrayList<>(ids);
        Collections.sort(out);
        return Collections.unmodifiableList(out);
    }

    private static String require(String nodeId) {
        return Objects.requireNonNull(nodeId, "nodeId");
    }
}
