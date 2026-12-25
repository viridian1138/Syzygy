/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.AxtRoomBuilder;
import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.event.AxtEvent;
import org.syzygy.axt.event.AxtEventBus;
import org.syzygy.axt.event.AxtEventHandler;
import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.AxtButtonState;
import org.syzygy.axt.widget.SelectableText;

/**
 * Server-side listener for XR controller events.
 *
 * <p>On controller movement it moves/orients the server-side controller visual and
 * pick-ray widgets via their widget APIs, updates designation (expanding labels,
 * highlighting buttons), and accumulates incremental JS for /axt/controller-update.
 * On trigger press/release it drives the designated AxtButton states and publishes
 * press/click events to the AxtEventBus.</p>
 */
public final class AxtControllerInteraction implements AxtEventHandler {

    private static final AxtControllerInteraction GLOBAL =
            new AxtControllerInteraction(AxtEventBus.global());

    private final AxtEventBus bus;
    private final AxtControllerRig[] rigs = AxtControllerRig.createAll();
    private final String[] designated = new String[AxtControllerRig.COUNT];
    private final String[] pressed = new String[AxtControllerRig.COUNT];
    private final StringBuilder pendingUpdates = new StringBuilder();

    public AxtControllerInteraction(AxtEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    public static AxtControllerInteraction global() {
        return GLOBAL;
    }

    public String designatedBy(int index) {
        checkIndex(index);
        synchronized (this) {
            return designated[index];
        }
    }

    public String pressedBy(int index) {
        checkIndex(index);
        synchronized (this) {
            return pressed[index];
        }
    }

    /** Processes an event, returning the generated JS without queuing it for clients. */
    public synchronized String handleAndReturnScript(AxtEvent event) {
        return process(event);
    }

    @Override
    public synchronized void handle(AxtEvent event) {
        String js = process(event);
        if (!js.isEmpty()) {
            pendingUpdates.append(js);
        }
    }

    /** Returns and clears the accumulated incremental update JS for clients. */
    public synchronized String drainUpdates() {
        String js = pendingUpdates.toString();
        pendingUpdates.setLength(0);
        return js;
    }

    public synchronized void clear() {
        pendingUpdates.setLength(0);
        for (int i = 0; i < AxtControllerRig.COUNT; i++) {
            designated[i] = null;
            pressed[i] = null;
        }
    }

    private String process(AxtEvent event) {
        Objects.requireNonNull(event, "event");
        Map<String, Object> payload = event.payload();
        switch (event.type()) {
            case AxtEvent.TYPE_CONTROLLER_MOVE:
                return onMove(event, payload);
            case AxtEvent.TYPE_TRIGGER_DOWN:
                return onTrigger(event, payload, true);
            case AxtEvent.TYPE_TRIGGER_UP:
                return onTrigger(event, payload, false);
            case AxtEvent.TYPE_CONTROLLER_CONNECT:
                return onConnect(payload, true);
            case AxtEvent.TYPE_CONTROLLER_DISCONNECT:
                return onConnect(payload, false);
            default:
                return "";
        }
    }

    private String onConnect(Map<String, Object> payload, boolean connected) {
        int index = indexOf(payload, "");
        GraphicsContext gc = newContext();
        AxtControllerRig rig = rigs[index];
        rig.visual.setConnected(connected, gc);
        rig.pickRay.setVisible(connected, gc);
        if (!connected) {
            applyDesignation(gc, index, null);
        }
        return gc.script();
    }

    private String onMove(AxtEvent event, Map<String, Object> payload) {
        int index = indexOf(payload, event.target());
        AxtControllerRig rig = rigs[index];
        GraphicsContext gc = newContext();
        double[] position = numbers(payload.get("position"));
        double[] rotation = numbers(payload.get("rotation"));

        rig.visual.setConnected(true, gc);
        rig.visual.setPosition(vector(position), gc);
        rig.visual.setRotation(vector(rotation), gc);
        rig.pickRay.setVisible(true, gc);
        rig.pickRay.setPosition(vector(position), gc);
        rig.pickRay.setRotation(vector(rotation), gc);

        String target = stringOrNull(payload.get("designated"));
        applyDesignation(gc, index, target);
        rig.pickRay.setDesignated(target, gc);
        return gc.script();
    }

    private String onTrigger(AxtEvent event, Map<String, Object> payload, boolean down) {
        int index = indexOf(payload, event.target());
        String target = stringOrNull(payload.get("designated"));
        if (target == null) {
            target = designated[index];
        }
        GraphicsContext gc = newContext();
        AxtRoomBuilder.ArtSceneWidgets widgets = AxtRoomBuilder.createWidgets();
        AxtButton button = buttonFor(widgets, target);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("hand", rigs[index].hand);
        data.put("index", index);
        data.put("button", "trigger");
        data.put("designated", target);

        if (down) {
            pressed[index] = target;
            if (button != null) {
                button.setState(AxtButtonState.PRESS, gc);
            }
            bus.publish(new AxtEvent(AxtEvent.TYPE_PRESS, target == null ? "" : target, data));
        } else {
            String released = pressed[index];
            pressed[index] = null;
            if (button != null) {
                button.setState(AxtButtonState.SELECT, gc);
            }
            bus.publish(new AxtEvent(AxtEvent.TYPE_CLICK, released == null ? "" : released, data));
        }
        return gc.script();
    }

    private void applyDesignation(GraphicsContext gc, int index, String target) {
        String previous = designated[index];
        if (Objects.equals(previous, target)) {
            return;
        }
        AxtRoomBuilder.ArtSceneWidgets widgets = AxtRoomBuilder.createWidgets();
        if (previous != null) {
            boolean other = otherHandDesignates(index, previous);
            if (AxtRoomBuilder.SELECTABLE_TEXT_ID.equals(previous)) {
                if (!other) {
                    widgets.selectableText.deselect(gc);
                }
            } else {
                AxtButton oldButton = buttonFor(widgets, previous);
                if (oldButton != null) {
                    oldButton.setState(other ? AxtButtonState.HOVER : AxtButtonState.IDLE, gc);
                }
            }
            publishDesignationEvent(AxtEvent.TYPE_UNDESIGNATE, index, previous);
        }
        if (target != null) {
            if (AxtRoomBuilder.SELECTABLE_TEXT_ID.equals(target)) {
                widgets.selectableText.select(gc);
            } else {
                AxtButton newButton = buttonFor(widgets, target);
                if (newButton != null) {
                    newButton.setState(AxtButtonState.HOVER, gc);
                }
            }
            publishDesignationEvent(AxtEvent.TYPE_DESIGNATE, index, target);
        }
        designated[index] = target;
    }

    private boolean otherHandDesignates(int index, String target) {
        for (int i = 0; i < AxtControllerRig.COUNT; i++) {
            if (i != index && target.equals(designated[i])) {
                return true;
            }
        }
        return false;
    }

    private void publishDesignationEvent(String type, int index, String target) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("hand", rigs[index].hand);
        data.put("index", index);
        bus.publish(new AxtEvent(type, target, data));
    }

    private static AxtButton buttonFor(AxtRoomBuilder.ArtSceneWidgets widgets, String id) {
        if (AxtRoomBuilder.ACTION_BUTTON_ID.equals(id)) {
            return widgets.actionButton;
        }
        if (AxtRoomBuilder.ANIMATED_WIDGET_ID.equals(id)) {
            return widgets.animatedCube;
        }
        return null;
    }

    private static GraphicsContext newContext() {
        return new GraphicsContext(new JsContext(), "scene", AxtRoomBuilder.APP_CONTEXT);
    }

    private static int indexOf(Map<String, Object> payload, String target) {
        Object raw = payload.get("index");
        if (raw instanceof Number) {
            return checkIndex(((Number) raw).intValue());
        }
        if (raw instanceof String) {
            try {
                return checkIndex(Integer.parseInt((String) raw));
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        Object hand = payload.get("hand");
        if (hand != null) {
            for (int i = 0; i < AxtControllerRig.COUNT; i++) {
                if (AxtControllerRig.HANDS[i].equals(String.valueOf(hand))) {
                    return i;
                }
            }
        }
        if (target != null && target.startsWith("controller-")) {
            try {
                return checkIndex(Integer.parseInt(target.substring("controller-".length())));
            } catch (NumberFormatException ignored) {
                // fall through
            }
        }
        return 0;
    }

    private static int checkIndex(int index) {
        if (index < 0 || index >= AxtControllerRig.COUNT) {
            throw new IllegalArgumentException("controller index out of range: " + index);
        }
        return index;
    }

    private static String stringOrNull(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value);
        return s.isEmpty() ? null : s;
    }

    private static double[] numbers(Object value) {
        if (value instanceof Iterable<?>) {
            double[] out = new double[3];
            int i = 0;
            for (Object item : (Iterable<?>) value) {
                if (i < 3 && item instanceof Number) {
                    out[i++] = ((Number) item).doubleValue();
                }
            }
            return out;
        }
        return new double[3];
    }

    private static Vector3 vector(double[] values) {
        return new Vector3(values[0], values[1], values[2]);
    }
}
