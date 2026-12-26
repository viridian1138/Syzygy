/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.syzygy.axt.AxtRoomBuilder;
import org.syzygy.axt.AxtScene;
import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.AxtLabel;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseServiceImpl implements WorkVerseService {

    public static final String APP_CONTEXT = "workverse";
    public static final String DEFAULT_ROOM_ID = "default";
    public static final String MARKER_SCENE = "workverse:scene";
    public static final String MARKER_ROOM_PREFIX = "workverse:room:";
    public static final String MARKER_TOOL_PREFIX = "workverse:tool:";
    public static final String MARKER_TELEPORT = "workverse:teleport";
    public static final String EVENT_PATH = "/workverse/event";
    public static final String SCENE_PATH = "/workverse/scene";
    public static final String PAGE_PATH = "/workverse";

    private final Map<String, String> rooms = new LinkedHashMap<>();
    private final Map<String, String> tools = new LinkedHashMap<>();
    private String currentRoomId = DEFAULT_ROOM_ID;

    @Override
    public String currentRoomId() { return currentRoomId; }

    @Override
    public void setCurrentRoom(String roomId) {
        this.currentRoomId = normalizeId(roomId, "roomId");
    }

    @Override
    public Map<String, String> rooms() { return Collections.unmodifiableMap(new LinkedHashMap<>(rooms)); }

    @Override
    public Map<String, String> tools() { return Collections.unmodifiableMap(new LinkedHashMap<>(tools)); }

    @Override
    public void registerRoom(String id, String label) {
        rooms.put(normalizeId(id, "id"), label == null ? "" : label);
    }

    @Override
    public void registerTool(String id, String label) {
        tools.put(normalizeId(id, "id"), label == null ? "" : label);
    }

    @Override
    public void teleport(String targetRoomId) {
        if (targetRoomId == null || targetRoomId.isEmpty() || TELEPORT_ROOM_ID.equals(targetRoomId)) {
            List<String> ids = new ArrayList<>(new TreeMap<>(rooms).keySet());
            if (ids.isEmpty()) return;
            int index = ids.indexOf(currentRoomId);
            currentRoomId = ids.get((index + 1) % ids.size());
            return;
        }
        setCurrentRoom(targetRoomId);
    }

    @Override
    public String assembleScene() {
        JsContext js = new JsContext();
        AxtScene scene = new AxtScene(APP_CONTEXT);
        GraphicsContext gc = scene.begin(js);
        gc.appendJs("scene.userData.kind = " + JsBuilder.string("workverse") + ";\n");
        gc.appendJs("scene.userData.currentRoom = " + JsBuilder.string(currentRoomId) + ";\n");
        gc.appendJs("  // " + MARKER_SCENE + "\n");
        gc.appendJs("  // " + MARKER_ROOM_PREFIX + currentRoomId + "\n");

        AxtRoomBuilder.emitLights(gc);
        AxtRoomBuilder.emitFloor(gc);

        AxtLabel label = new AxtLabel("WorkVerse - " + currentRoomId);
        label.setElementId("workverseRoomLabel");
        label.setPosition(new Vector3(-0.6, 1.7, -2.0));
        label.emitInto(gc);
        label.addToScene(gc);

        AxtButton teleport = new AxtButton("Teleport");
        teleport.setElementId("workverseTeleport");
        teleport.setPosition(new Vector3(0, 1.2, -1.5));
        teleport.emitInto(gc);
        teleport.addToScene(gc);
        gc.appendJs("  // " + MARKER_TELEPORT + "\n");
        gc.appendJs("workverseTeleport.userData.kind = " + JsBuilder.string("workverse-teleport") + ";\n");
        gc.appendJs("workverseTeleport.addEventListener(\"click\", function () {\n");
        gc.appendJs("  AXT.postEventTo(" + JsBuilder.string(EVENT_PATH)
                + ", \"workverse-teleport\", \"workverseTeleport\", {});\n");
        gc.appendJs("});\n");
        gc.appendJs("tmpObj." + APP_CONTEXT + ".teleport = workverseTeleport;\n");

        int slot = 0;
        for (Map.Entry<String, String> tool : new TreeMap<>(tools).entrySet()) {
            String id = "workverseTool_" + sanitize(tool.getKey());
            AxtButton button = new AxtButton(tool.getValue().isEmpty() ? tool.getKey() : tool.getValue());
            button.setElementId(JsBuilder.identifier(id));
            button.setPosition(new Vector3(-1.0 + slot * 1.0, 1.0, -2.2));
            button.emitInto(gc);
            button.addToScene(gc);
            gc.appendJs("  // " + MARKER_TOOL_PREFIX + tool.getKey() + "\n");
            gc.appendJs(id + ".userData.kind = " + JsBuilder.string("workverse-tool") + ";\n");
            gc.appendJs("tmpObj." + APP_CONTEXT + "." + id + " = " + id + ";\n");
            slot++;
        }

        scene.end(js);
        return js.build();
    }

    private static String normalizeId(String id, String name) {
        String value = Objects.requireNonNull(id, name);
        if (value.isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        return value;
    }

    private static String sanitize(String text) {
        String cleaned = text.replaceAll("[^A-Za-z0-9_]", "_");
        return cleaned.isEmpty() ? "_" : cleaned;
    }
}
