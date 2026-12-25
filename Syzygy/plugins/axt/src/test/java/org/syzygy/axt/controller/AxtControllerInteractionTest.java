/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.controller;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.syzygy.axt.event.AxtEvent;
import org.syzygy.axt.event.AxtEventBus;
import org.syzygy.axt.event.AxtEventHandler;

public final class AxtControllerInteractionTest {
    private AxtControllerInteractionTest() {}

    public static void testDesignationMovesPickRayAndExpandsLabel() {
        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(move(0, "selectableText", 0.1, 1.4, -1.2, 0.25));
        String js = interaction.drainUpdates();
        assertTrue(js.contains("tmpObj.artScene.controller0.visible = true;"), js);
        assertTrue(js.contains("tmpObj.artScene.controller0.position.set(0.1, 1.4, -1.2);"), js);
        assertTrue(js.contains("tmpObj.artScene.controller0.rotation.set(0, 0.25, 0);"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.visible = true;"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.position.set(0.1, 1.4, -1.2);"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.rotation.set(0, 0.25, 0);"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.userData.designated = \"selectableText\";"), js);
        assertTrue(js.contains("tmpObj.artScene.selectableText.scale.set(2, 2, 2);"), js);
        assertTrue(js.contains("AXT.postEvent(\"select\", \"selectableText\""), js);
        assertEquals("selectableText", interaction.designatedBy(0));
        assertEvent(bus, AxtEvent.TYPE_DESIGNATE, "selectableText");

        interaction.handle(move(0, "selectableText", 0.1, 1.4, -1.2, 0.25));
        String repeated = interaction.drainUpdates();
        assertTrue(!repeated.contains("selectableText.scale.set"), "unchanged designation must not re-select");
        assertTrue(repeated.contains("tmpObj.artScene.controller0.position.set(0.1, 1.4, -1.2);"),
                "controller pose should still update");
    }

    public static void testTriggerPressAndReleaseDriveButton() {
        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(move(1, "actionButton", -0.5, 1.4, -1.0, 0));
        assertTrue(interaction.drainUpdates().contains(
                "tmpObj.artScene.actionButton.userData.setState(\"hover\");"));

        interaction.handle(AxtEvent.parse("{\"type\":\"trigger-down\",\"target\":\"controller-1\","
                + "\"payload\":{\"hand\":\"right\",\"index\":1,\"designated\":\"actionButton\"}}"));
        String down = interaction.drainUpdates();
        assertTrue(down.contains("tmpObj.artScene.actionButton.userData.setState(\"press\");"), down);
        assertEvent(bus, AxtEvent.TYPE_PRESS, "actionButton");
        assertEquals("actionButton", interaction.pressedBy(1));

        interaction.handle(AxtEvent.parse("{\"type\":\"trigger-up\",\"target\":\"controller-1\","
                + "\"payload\":{\"hand\":\"right\",\"index\":1}}"));
        String up = interaction.drainUpdates();
        assertTrue(up.contains("tmpObj.artScene.actionButton.userData.setState(\"select\");"), up);
        assertEvent(bus, AxtEvent.TYPE_CLICK, "actionButton");
        assertNull(interaction.pressedBy(1));
    }

    public static void testDesignationChangeUndesignatesLabelAndHighlightsButton() {
        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(move(0, "selectableText", 0, 1.4, -1, 0));
        interaction.drainUpdates();

        interaction.handle(move(0, "actionButton", 0, 1.4, -1, 0));
        String js = interaction.drainUpdates();
        assertTrue(js.contains("tmpObj.artScene.selectableText.scale.set(1, 1, 1);"), js);
        assertTrue(js.contains("AXT.postEvent(\"deselect\", \"selectableText\""), js);
        assertTrue(js.contains("tmpObj.artScene.actionButton.userData.setState(\"hover\");"), js);
        assertEvent(bus, AxtEvent.TYPE_UNDESIGNATE, "selectableText");

        interaction.handle(move(0, null, 0, 1.4, -1, 0));
        String cleared = interaction.drainUpdates();
        assertTrue(cleared.contains("tmpObj.artScene.actionButton.userData.setState(\"idle\");"), cleared);
        assertTrue(cleared.contains("tmpObj.artScene.pickRay0.userData.designated = null;"), cleared);
    }

    public static void testTwoHandsKeepLabelExpandedUntilBothUndesignate() {
        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(move(0, "selectableText", 0, 1.4, -1, 0));
        interaction.handle(move(1, "selectableText", 1, 1.4, -1, 0));
        interaction.drainUpdates();

        interaction.handle(move(0, null, 0, 1.4, -1, 0));
        String firstClear = interaction.drainUpdates();
        assertTrue(!firstClear.contains("tmpObj.artScene.selectableText.scale.set(1, 1, 1);"),
                "label should stay expanded while other hand designates it");

        interaction.handle(move(1, null, 1, 1.4, -1, 0));
        String secondClear = interaction.drainUpdates();
        assertTrue(secondClear.contains("tmpObj.artScene.selectableText.scale.set(1, 1, 1);"), secondClear);
    }

    public static void testDeterministicReplayAndControllerConnect() {
        String first = replay();
        assertEquals(first, replay());

        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(AxtEvent.parse("{\"type\":\"controller-connect\",\"target\":\"controller-0\","
                + "\"payload\":{\"hand\":\"left\",\"index\":0}}"));
        String js = interaction.drainUpdates();
        assertTrue(js.contains("tmpObj.artScene.controller0.visible = true;"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.visible = true;"), js);
    }

    private static String replay() {
        RecordingBus bus = new RecordingBus();
        AxtControllerInteraction interaction = new AxtControllerInteraction(bus);
        interaction.handle(move(0, "selectableText", 0.2, 1.3, -1.1, 0.3));
        interaction.handle(AxtEvent.parse("{\"type\":\"trigger-down\",\"target\":\"controller-0\","
                + "\"payload\":{\"hand\":\"left\",\"index\":0,\"designated\":\"selectableText\"}}"));
        interaction.handle(AxtEvent.parse("{\"type\":\"trigger-up\",\"target\":\"controller-0\","
                + "\"payload\":{\"hand\":\"left\",\"index\":0}}"));
        return interaction.drainUpdates();
    }

    private static AxtEvent move(int index, String designated, double x, double y, double z, double rotY) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"type\":\"controller-move\",\"target\":\"controller-").append(index)
                .append("\",\"payload\":{\"hand\":\"").append(index == 0 ? "left" : "right")
                .append("\",\"index\":").append(index)
                .append(",\"position\":[").append(x).append(",").append(y).append(",").append(z)
                .append("],\"rotation\":[0,").append(rotY).append(",0],\"designated\":")
                .append(designated == null ? "null" : "\"" + designated + "\"")
                .append("}}");
        return AxtEvent.parse(sb.toString());
    }

    private static void assertEvent(RecordingBus bus, String type, String target) {
        for (AxtEvent e : bus.events) {
            if (type.equals(e.type()) && target.equals(e.target())) {
                assertNotNull(e);
                return;
            }
        }
        assertTrue(false, "missing published event: " + type + " -> " + target);
    }

    private static final class RecordingBus extends AxtEventBus {
        final List<AxtEvent> events = new ArrayList<>();
        @Override public AxtEvent publish(AxtEvent event) {
            events.add(event);
            return event;
        }
    }
}
