/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.controller;

import java.util.Objects;

import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.widget.ControllerVisual;
import org.syzygy.axt.widget.PickRay;

/**
 * Server-side XR hand controller rig: an oriented controller visual plus an
 * oriented pick-ray attached to the same pose.
 */
public final class AxtControllerRig {

    public static final String[] HANDS = { "left", "right" };
    public static final int COUNT = HANDS.length;

    public final int index;
    public final String hand;
    public final ControllerVisual visual;
    public final PickRay pickRay;

    private AxtControllerRig(int index, String hand, ControllerVisual visual, PickRay pickRay) {
        this.index = index;
        this.hand = hand;
        this.visual = visual;
        this.pickRay = pickRay;
    }

    public static AxtControllerRig create(int index, GraphicsContext gc) {
        Objects.requireNonNull(gc, "gc");
        AxtControllerRig[] all = createAll();
        if (index < 0 || index >= COUNT) {
            throw new IllegalArgumentException("controller index out of range: " + index);
        }
        AxtControllerRig rig = all[index];
        rig.visual.emitInto(gc);
        rig.visual.addToScene(gc);
        rig.pickRay.emitInto(gc);
        rig.pickRay.addToScene(gc);
        return rig;
    }

    public static AxtControllerRig[] createAll() {
        AxtControllerRig[] rigs = new AxtControllerRig[COUNT];
        for (int i = 0; i < COUNT; i++) {
            String hand = HANDS[i];
            ControllerVisual visual = new ControllerVisual(hand);
            visual.setElementId("controller" + i);
            PickRay pickRay = new PickRay(hand);
            pickRay.setElementId("pickRay" + i);
            rigs[i] = new AxtControllerRig(i, hand, visual, pickRay);
        }
        return rigs;
    }
}
