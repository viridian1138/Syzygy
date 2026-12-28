/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.syzygy.axt.AxtRoomBuilder;
import org.syzygy.axt.AxtScene;
import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsBuilder;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.AxtLabel;
import org.syzygy.core.workverse.RoomConfig;
import org.syzygy.core.workverse.VirtualRoom;
import org.syzygy.core.workverse.VirtualTool;
import org.syzygy.core.workverse.WorkVerseService;

public final class WorkVerseServiceImpl implements WorkVerseService {

    public static final String APP_CONTEXT = "workverse";
    public static final String DEFAULT_ROOM_ID = "default";
    public static final String MARKER_SCENE = "workverse:scene";
    public static final String MARKER_ROOM_PREFIX = "workverse:room:";
    public static final String MARKER_TOOL_PREFIX = "workverse:tool:";
    public static final String MARKER_TOOL_2D_PREFIX = "workverse:tool2d:";
    public static final String MARKER_TOOL_3D_PREFIX = "workverse:tool3d:";
    public static final String MARKER_TELEPORT = "workverse:teleport";
    public static final String EVENT_PATH = "/workverse/event";
    public static final String SCENE_PATH = "/workverse/scene";
    public static final String ROOMS_PATH = "/workverse/rooms";
    public static final String TOOLS_PATH = "/workverse/tools";
    public static final String PAGE_PATH = "/workverse";

    private final Map<String, VirtualRoom> legacyRooms = new LinkedHashMap<>();
    private final Map<String, VirtualTool> legacyTools = new LinkedHashMap<>();
    private final Set<String> globalTools = new TreeSet<>();
    private final Map<String, Set<String>> roomTools = new TreeMap<>();
    private final Map<String, String> tools = new LinkedHashMap<>();
    private RoomRegistry roomRegistry;
    private ToolRegistry toolRegistry;
    private String currentRoomId = DEFAULT_ROOM_ID;

    public WorkVerseServiceImpl() {
        this(null);
    }

    public WorkVerseServiceImpl(RoomRegistry roomRegistry) {
        attachRoomRegistry(roomRegistry);
    }

    public void attachRoomRegistry(RoomRegistry roomRegistry) {
        if (this.roomRegistry != null) {
            this.roomRegistry.removeRoomsChangedListener(this::onRoomsChanged);
        }
        this.roomRegistry = roomRegistry;
        if (roomRegistry != null) {
            roomRegistry.addRoomsChangedListener(this::onRoomsChanged);
            onRoomsChanged();
        }
    }

    public void attachToolRegistry(ToolRegistry toolRegistry) {
        if (this.toolRegistry != null) {
            this.toolRegistry.removeToolsChangedListener(this::onToolsChanged);
        }
        this.toolRegistry = toolRegistry;
        if (toolRegistry != null) {
            toolRegistry.addToolsChangedListener(this::onToolsChanged);
            onToolsChanged();
        }
    }

    @Override
    public String currentRoomId() { return currentRoomId; }

    @Override
    public VirtualRoom currentRoom() {
        for (VirtualRoom room : rooms()) {
            if (room.id().equals(currentRoomId)) {
                return room;
            }
        }
        return null;
    }

    @Override
    public void setCurrentRoom(String roomId) {
        String id = normalizeId(roomId, "roomId");
        if (findRoom(id) == null) {
            throw new IllegalArgumentException("Unknown room: " + id);
        }
        currentRoomId = id;
    }

    @Override
    public List<VirtualRoom> rooms() {
        List<VirtualRoom> all = new ArrayList<>();
        if (roomRegistry != null) {
            all.addAll(roomRegistry.rooms());
        }
        for (VirtualRoom room : legacyRooms.values()) {
            if (findRoomById(all, room.id()) == null) {
                all.add(room);
            }
        }
        all.sort(RoomRegistry.ORDER);
        return Collections.unmodifiableList(all);
    }

    @Override
    public Map<String, String> tools() { return Collections.unmodifiableMap(new LinkedHashMap<>(tools)); }

    @Override
    public List<VirtualTool> availableTools() {
        List<VirtualTool> all = new ArrayList<>();
        if (toolRegistry != null) {
            all.addAll(toolRegistry.availableTools());
        }
        for (VirtualTool tool : legacyTools.values()) {
            if (findToolById(all, tool.id()) == null) {
                all.add(tool);
            }
        }
        all.sort(ToolRegistry.ORDER);
        return Collections.unmodifiableList(all);
    }

    @Override
    public List<String> listTools(String roomId) {
        String id = knownRoom(roomId);
        List<String> result = new ArrayList<>(globalTools);
        Set<String> assigned = roomTools.get(id);
        if (assigned != null) {
            for (String toolId : assigned) {
                if (!result.contains(toolId)) result.add(toolId);
            }
        }
        result.sort(TOOL_ID_ORDER);
        return Collections.unmodifiableList(result);
    }

    @Override
    public void addTool(String roomId, String toolId) {
        String id = knownRoom(roomId);
        VirtualTool tool = requireTool(toolId);
        roomTools.computeIfAbsent(id, k -> new TreeSet<>()).add(tool.id());
    }

    @Override
    public void removeTool(String roomId, String toolId) {
        String id = knownRoom(roomId);
        VirtualTool tool = requireTool(toolId);
        Set<String> assigned = roomTools.get(id);
        if (assigned != null) {
            assigned.remove(tool.id());
        }
    }

    @Override
    public void registerRoom(String id, String label) {
        String roomId = normalizeId(id, "id");
        String name = label == null || label.isEmpty() ? roomId : label;
        legacyRooms.put(roomId, new StaticRoom(roomId, name));
        onRoomsChanged();
    }

    @Override
    public void registerTool(String id, String label) {
        String toolId = normalizeId(id, "id");
        String title = label == null || label.isEmpty() ? toolId : label;
        tools.put(toolId, title);
        legacyTools.put(toolId, new StaticTool(toolId, title, false));
        globalTools.add(toolId);
    }

    @Override
    public void teleport(String targetRoomId) {
        if (targetRoomId == null || targetRoomId.isEmpty() || TELEPORT_ROOM_ID.equals(targetRoomId)) {
            List<VirtualRoom> available = rooms();
            if (available.isEmpty()) return;
            int index = -1;
            for (int i = 0; i < available.size(); i++) {
                if (available.get(i).id().equals(currentRoomId)) {
                    index = i;
                    break;
                }
            }
            currentRoomId = available.get((index + 1) % available.size()).id();
            return;
        }
        setCurrentRoom(targetRoomId);
    }

    @Override
    public String assembleScene() {
        AxtScene scene = new AxtScene(APP_CONTEXT);
        GraphicsContext gc = scene.graphics();
        VirtualRoom active = currentRoom();
        gc.appendJs("scene.userData.kind = " + JsBuilder.string("workverse") + ";\n");
        gc.appendJs("scene.userData.currentRoom = " + JsBuilder.string(currentRoomId) + ";\n");
        gc.appendJs("scene.userData.currentRoomName = "
                + JsBuilder.string(active == null ? currentRoomId : active.displayName()) + ";\n");
        gc.appendJs("scene.userData.rooms = " + roomsJson() + ";\n");
        gc.appendJs("scene.userData.availableTools = " + toolsJson(availableTools()) + ";\n");
        gc.appendJs("scene.userData.roomTools = " + JsBuilder.stringArray(listTools(currentRoomId)) + ";\n");
        gc.appendJs("  // " + MARKER_SCENE + "\n");
        gc.appendJs("  // " + MARKER_ROOM_PREFIX + currentRoomId + "\n");

        AxtRoomBuilder.emitLights(gc);
        AxtRoomBuilder.emitFloor(gc);

        if (active != null) {
            RoomConfig config = active.config();
            if (config != null && config.walls()) {
                AxtRoomBuilder.emitWalls(gc);
            }
            if (config != null && config.desk()) {
                AxtRoomBuilder.emitDesk(gc);
            }
            active.contributeScene(scene);
        }

        AxtLabel label = new AxtLabel("WorkVerse - "
                + (active == null ? currentRoomId : active.displayName()));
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
        for (String toolId : listTools(currentRoomId)) {
            VirtualTool tool = findTool(toolId);
            if (tool == null) continue;
            String id = "workverseTool_" + sanitize(tool.id());
            AxtScene toolScene = new AxtScene(APP_CONTEXT);
            tool.contributeScene(scene, toolScene);
            gc.appendJs("  // " + MARKER_TOOL_PREFIX + tool.id() + "\n");
            gc.appendJs("  // " + (tool.is2D() ? MARKER_TOOL_2D_PREFIX : MARKER_TOOL_3D_PREFIX)
                    + tool.id() + "\n");
            toolScene.emitInto(gc);

            AxtButton button = new AxtButton(tool.title());
            button.setElementId(JsBuilder.identifier(id));
            button.setPosition(new Vector3(-1.0 + slot * 1.0, 1.0, -2.2));
            button.emitInto(gc);
            button.addToScene(gc);
            gc.appendJs(id + ".userData.kind = " + JsBuilder.string("workverse-tool") + ";\n");
            gc.appendJs(id + ".userData.toolId = " + JsBuilder.string(tool.id()) + ";\n");
            gc.appendJs(id + ".userData.is2D = " + JsBuilder.bool(tool.is2D()) + ";\n");
            gc.appendJs("tmpObj." + APP_CONTEXT + "." + id + " = " + id + ";\n");
            slot++;
        }

        scene.emitInto(gc);
        scene.end(scene.js());
        return scene.js().build();
    }

    public String roomsJson() {
        StringBuilder out = new StringBuilder("[");
        boolean first = true;
        for (VirtualRoom room : rooms()) {
            if (!first) out.append(',');
            first = false;
            out.append("{\"id\":").append(JsBuilder.string(room.id()))
                    .append(",\"displayName\":").append(JsBuilder.string(room.displayName()))
                    .append('}');
        }
        return out.append(']').toString();
    }

    public static String toolsJson(List<VirtualTool> tools) {
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < tools.size(); i++) {
            if (i > 0) out.append(',');
            VirtualTool tool = tools.get(i);
            out.append("{\"id\":").append(JsBuilder.string(tool.id()))
                    .append(",\"title\":").append(JsBuilder.string(tool.title()))
                    .append(",\"is2D\":").append(JsBuilder.bool(tool.is2D()))
                    .append('}');
        }
        return out.append(']').toString();
    }

    private VirtualRoom findRoom(String id) {
        for (VirtualRoom room : rooms()) {
            if (room.id().equals(id)) {
                return room;
            }
        }
        return null;
    }

    private VirtualTool findTool(String id) {
        for (VirtualTool tool : availableTools()) {
            if (tool.id().equals(id)) {
                return tool;
            }
        }
        return null;
    }

    private VirtualTool requireTool(String toolId) {
        String id = normalizeId(toolId, "toolId");
        VirtualTool tool = findTool(id);
        if (tool == null) {
            throw new IllegalArgumentException("Unknown tool: " + id);
        }
        return tool;
    }

    private String knownRoom(String roomId) {
        String id = normalizeId(roomId, "roomId");
        if (!DEFAULT_ROOM_ID.equals(id) && findRoom(id) == null) {
            throw new IllegalArgumentException("Unknown room: " + id);
        }
        return id;
    }

    private void onRoomsChanged() {
        if (!DEFAULT_ROOM_ID.equals(currentRoomId) && !TELEPORT_ROOM_ID.equals(currentRoomId)
                && findRoom(currentRoomId) == null) {
            List<VirtualRoom> available = rooms();
            currentRoomId = available.isEmpty() ? DEFAULT_ROOM_ID : available.get(0).id();
        }
        roomTools.keySet().removeIf(id -> !DEFAULT_ROOM_ID.equals(id) && findRoom(id) == null);
    }

    private void onToolsChanged() {
        Set<String> available = new TreeSet<>();
        for (VirtualTool tool : availableTools()) {
            available.add(tool.id());
        }
        globalTools.retainAll(available);
        for (Set<String> assigned : roomTools.values()) {
            assigned.retainAll(available);
        }
    }

    private static VirtualRoom findRoomById(List<VirtualRoom> rooms, String id) {
        for (VirtualRoom room : rooms) {
            if (room.id().equals(id)) return room;
        }
        return null;
    }

    private static VirtualTool findToolById(List<VirtualTool> tools, String id) {
        for (VirtualTool tool : tools) {
            if (tool.id().equals(id)) return tool;
        }
        return null;
    }

    private final Comparator<String> TOOL_ID_ORDER = Comparator.<String, String>comparing(
            id -> {
                VirtualTool tool = findTool(id);
                return tool == null ? id : tool.title();
            }).thenComparing(id -> id);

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

    private static final class StaticRoom implements VirtualRoom {
        private final String id;
        private final String displayName;

        StaticRoom(String id, String displayName) {
            this.id = id;
            this.displayName = displayName;
        }

        @Override public String id() { return id; }
        @Override public String displayName() { return displayName; }
        @Override public RoomConfig config() { return RoomConfig.DEFAULT; }
        @Override public void contributeScene(AxtScene scene) { }
    }

    private static final class StaticTool implements VirtualTool {
        private final String id;
        private final String title;
        private final boolean is2D;

        StaticTool(String id, String title, boolean is2D) {
            this.id = id;
            this.title = title;
            this.is2D = is2D;
        }

        @Override public String id() { return id; }
        @Override public String title() { return title; }
        @Override public boolean is2D() { return is2D; }
        @Override public void contributeScene(AxtScene roomScene, AxtScene toolScene) { }
    }
}
