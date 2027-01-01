/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.axt.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.AxtRoomBuilder;
import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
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
    private final List<String> appContexts = new ArrayList<>(List.of(AxtRoomBuilder.APP_CONTEXT));
    private final String[] designated = new String[AxtControllerRig.COUNT];
    private final String[] pressed = new String[AxtControllerRig.COUNT];
    private final StringBuilder pendingUpdates = new StringBuilder();

    public AxtControllerInteraction(AxtEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    public static AxtControllerInteraction global() {
        return GLOBAL;
    }

    public synchronized void addApplicationContext(String appContext) {
        String id = JsBuilder.identifier(Objects.requireNonNull(appContext, "appContext"));
        if (!appContexts.contains(id)) {
            appContexts.add(id);
        }
    }

    public synchronized void removeApplicationContext(String appContext) {
        appContexts.remove(appContext);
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

    private synchronized List<String> contexts() {
        return List.copyOf(appContexts);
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
        AxtControllerRig rig = rigs[index];
        StringBuilder out = new StringBuilder();
        for (String context : contexts()) {
            GraphicsContext gc = newContext(context);
            rig.visual.setConnected(connected, gc);
            rig.pickRay.setVisible(connected, gc);
            out.append(guard(context, gc.script()));
        }
        if (!connected) {
            out.append(applyDesignation(index, null));
        }
        return out.toString();
    }

    private String onMove(AxtEvent event, Map<String, Object> payload) {
        int index = indexOf(payload, event.target());
        AxtControllerRig rig = rigs[index];
        double[] position = numbers(payload.get("position"));
        double[] rotation = numbers(payload.get("rotation"));
        String target = stringOrNull(payload.get("designated"));
        StringBuilder out = new StringBuilder();
        for (String context : contexts()) {
            GraphicsContext gc = newContext(context);
            rig.visual.setConnected(true, gc);
            rig.visual.setPosition(vector(position), gc);
            rig.visual.setRotation(vector(rotation), gc);
            rig.pickRay.setVisible(true, gc);
            rig.pickRay.setPosition(vector(position), gc);
            rig.pickRay.setRotation(vector(rotation), gc);
            rig.pickRay.setDesignated(target, gc);
            out.append(guard(context, gc.script()));
        }
        out.append(applyDesignation(index, target));
        return out.toString();
    }

    private String onTrigger(AxtEvent event, Map<String, Object> payload, boolean down) {
        int index = indexOf(payload, event.target());
        String target = stringOrNull(payload.get("designated"));
        if (target == null) {
            target = designated[index];
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("hand", rigs[index].hand);
        data.put("index", index);
        data.put("button", "trigger");
        data.put("designated", target);
        StringBuilder out = new StringBuilder();
        if (down) {
            pressed[index] = target;
            for (String context : contexts()) {
                out.append(guard(context, buttonStateScript(context, target, AxtButtonState.PRESS)));
            }
            bus.publish(new AxtEvent(AxtEvent.TYPE_PRESS, target == null ? "" : target, data));
        } else {
            String released = pressed[index];
            pressed[index] = null;
            for (String context : contexts()) {
                out.append(guard(context, buttonStateScript(context, target, AxtButtonState.SELECT)));
            }
            bus.publish(new AxtEvent(AxtEvent.TYPE_CLICK, released == null ? "" : released, data));
        }
        return out.toString();
    }

    private String applyDesignation(int index, String target) {
        String previous = designated[index];
        if (Objects.equals(previous, target)) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String context : contexts()) {
            GraphicsContext gc = newContext(context);
            if (previous != null) {
                boolean other = otherHandDesignates(index, previous);
                if (AxtRoomBuilder.SELECTABLE_TEXT_ID.equals(previous)) {
                    if (!other) {
                        widgets().selectableText.deselect(gc);
                    }
                } else {
                    gc.appendJs(buttonStateScript(context, previous,
                            other ? AxtButtonState.HOVER : AxtButtonState.IDLE));
                }
            }
            if (target != null) {
                if (AxtRoomBuilder.SELECTABLE_TEXT_ID.equals(target)) {
                    widgets().selectableText.select(gc);
                } else {
                    gc.appendJs(buttonStateScript(context, target, AxtButtonState.HOVER));
                }
            }
            out.append(guard(context, gc.script()));
        }
        designated[index] = target;
        if (previous != null) {
            publishDesignationEvent(AxtEvent.TYPE_UNDESIGNATE, index, previous);
        }
        if (target != null) {
            publishDesignationEvent(AxtEvent.TYPE_DESIGNATE, index, target);
        }
        return out.toString();
    }

    private static String buttonStateScript(String context, String target, AxtButtonState state) {
        if (target == null) {
            return "";
        }
        GraphicsContext gc = newContext(context);
        AxtButton button = buttonFor(widgets(), target);
        if (button != null) {
            button.setState(state, gc);
            return gc.script();
        }
        try {
            String obj = "tmpObj." + JsBuilder.identifier(context) + "." + JsBuilder.identifier(target);
            gc.appendJs("if (" + obj + ".userData && typeof " + obj + ".userData.setState === \"function\") {\n");
            gc.appendJs("  " + obj + ".userData.setState(" + JsBuilder.string(state.id()) + ");\n");
            gc.appendJs("}\n");
            return gc.script();
        } catch (IllegalArgumentException ignored) {
            return "";
        }
    }

    private static String guard(String context, String script) {
        if (script == null || script.isEmpty()) {
            return "";
        }
        JsBuilder js = new JsBuilder();
        js.line("if (tmpObj." + JsBuilder.identifier(context) + ") {");
        for (String line : script.split("\n", -1)) {
            if (!line.isEmpty()) {
                js.line("  " + line);
            }
        }
        js.line("}");
        return js.build();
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

    private static AxtRoomBuilder.ArtSceneWidgets widgets() {
        return AxtRoomBuilder.createWidgets();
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

    private static GraphicsContext newContext(String appContext) {
        return new GraphicsContext(new JsContext(), "scene", appContext);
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
