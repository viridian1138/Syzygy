/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.example.room.debug;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.syzygy.axt.AxtScene;
import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.Voyager;
import org.syzygy.workverse.RoomConfig;
import org.syzygy.workverse.VirtualRoom;
import org.syzygy.workverse.WorkVerseService;

public final class DebugRoomTest {
    private DebugRoomTest() {}

    public static void testRoomConfigMarkersAndDefaultToolIds() {
        DebugRoom room = new DebugRoom();
        assertEquals(DebugRoom.ID, room.id(), "id");
        assertEquals(DebugRoom.DISPLAY_NAME, room.displayName(), "displayName");
        assertEquals(new RoomConfig(true, false), room.config(), "config");
        assertEquals(List.of("tool.debug", "tool.breakpoints", "tool.console", "tool.callhierarchy"),
                room.defaultToolIds(), "default tool ids");

        String js = snapshot(room);
        assertTrue(js.contains(DebugRoom.MARKER), js);
        assertTrue(js.contains(DebugRoom.MARKER_FLOOR), js);
        assertTrue(js.contains(DebugRoom.MARKER_LAYOUT), js);
        assertTrue(js.contains("workverse-room-floor"), js);
        assertFalse(js.contains("workverse-room-desk"), js);
        assertEquals(js, snapshot(room), "deterministic scene markers");
    }

    public static void testRoomDiscoveryTeleportAndScene() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("debug-room-test");
        Voyager voyager = null;
        try {
            for (String plugin : List.of("core", "socketservices", "axt", "wnf", "workverse")) {
                String id = "core".equals(plugin) ? "syzygy.core" : "syzygy." + plugin;
                Path dir = temp.resolve(id);
                Files.createDirectories(dir);
                Path source = "core".equals(plugin)
                        ? Path.of("syzygy-core", "src", "main", "plugin", "plugin.json")
                        : Path.of("plugins", plugin, "src", "main", "plugin", "plugin.json");
                Files.copy(source, dir.resolve("plugin.json"));
            }
            Path roomDir = temp.resolve("example.room.debug");
            Files.createDirectories(roomDir);
            Files.copy(Path.of("plugins", "examples", "room-debug", "src", "main", "plugin", "plugin.json"),
                    roomDir.resolve("plugin.json"));
            Path toolDir = temp.resolve("example.tool.debug");
            Files.createDirectories(toolDir);
            Files.writeString(toolDir.resolve("plugin.json"), "{"
                    + "\"id\":\"example.tool.debug\",\"name\":\"Debug\",\"version\":\"0.1.0\",\"autoStart\":true,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usages\":[{\"usagePoint\":\"" + WellKnownUsagePoints.VIRTUAL_TOOL + "\","
                    + "\"class\":\"" + TestDebugTool.class.getName() + "\"}]}\n");

            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            voyager.start(props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");
            assertEquals(List.of(DebugRoom.ID),
                    service.rooms().stream().map(VirtualRoom::id).toList(), "room in teleport list");
            assertEquals(DebugRoom.DISPLAY_NAME, findRoom(service).displayName(), "display name");
            assertFalse(service.currentRoomId().equals(DebugRoom.ID), "starts in default room");

            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();
            String before = httpGet(base + "workverse/scene");
            assertFalse(before.contains(DebugRoom.MARKER), "room markers absent before teleport");

            service.teleport(DebugRoom.ID);
            assertEquals(DebugRoom.ID, service.currentRoomId(), "teleported to Debug room");
            assertEquals(List.of("tool.debug"), service.listTools(DebugRoom.ID),
                    "only present default tools applied");
            String scene = httpGet(base + "workverse/scene");
            assertTrue(scene.contains(DebugRoom.MARKER), scene);
            assertTrue(scene.contains(DebugRoom.MARKER_FLOOR), scene);
            assertTrue(scene.contains(DebugRoom.MARKER_LAYOUT), scene);
            assertTrue(scene.contains("room:walls"), "walls emitted");
            assertTrue(scene.contains("workverse:tool:tool.debug"), "default tool emitted");
            assertFalse(scene.contains("room:desk"), "desk absent when desk=false");
            assertFalse(scene.contains("workverse-room-desk"), "no desk scene object");
            assertEquals(scene, service.assembleScene(), "stable scene snapshot");
        } finally {
            if (voyager != null) {
                for (String id : List.of("example.tool.debug", "example.room.debug", "syzygy.workverse",
                        "syzygy.wnf", "syzygy.axt", "syzygy.socketservices")) {
                    try { voyager.stopPlugin(id); } catch (Exception ignored) { }
                }
            }
            if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    private static String snapshot(DebugRoom room) {
        AxtScene scene = new AxtScene("workverse");
        room.contributeScene(scene);
        return scene.buildScript();
    }

    private static VirtualRoom findRoom(WorkVerseService service) {
        for (VirtualRoom room : service.rooms()) {
            if (room.id().equals(DebugRoom.ID)) return room;
        }
        return null;
    }

    private static String httpGet(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        try (InputStream is = conn.getInputStream()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } finally {
            conn.disconnect();
        }
    }

    private static void deleteTree(Path root) throws Exception {
        if (root == null || !Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path p : paths) Files.deleteIfExists(p);
        }
    }
}
