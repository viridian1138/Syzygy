/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StopPlan {
    private final String targetId;
    private final List<String> stopOrder;
    private final List<String> activeAffected;
    private final List<String> alreadyStoppedSkipped;

    public StopPlan(String targetId, List<String> stopOrder, List<String> activeAffected, List<String> alreadyStoppedSkipped) {
        this.targetId = targetId;
        this.stopOrder = copy(stopOrder);
        this.activeAffected = copy(activeAffected);
        this.alreadyStoppedSkipped = copy(alreadyStoppedSkipped);
    }

    public String targetId() { return targetId; }
    public List<String> stopOrder() { return stopOrder; }
    public List<String> activeAffected() { return activeAffected; }
    public List<String> alreadyStoppedSkipped() { return alreadyStoppedSkipped; }

    private static List<String> copy(List<String> in) {
        if (in == null || in.isEmpty()) return Collections.emptyList();
        return Collections.unmodifiableList(new ArrayList<>(in));
    }
}
