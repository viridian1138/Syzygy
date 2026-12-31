/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.example.room.java;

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
import org.syzygy.workverse.WorkVerseService;

public final class JavaRoomTest {
    private JavaRoomTest() {}

    public static void testRoomConfigMarkersAndDefaultToolIds() {
        JavaRoom room = new JavaRoom();
        assertEquals(JavaRoom.ID, room.id(), "id");
        assertEquals(JavaRoom.DISPLAY_NAME, room.displayName(), "displayName");
        assertEquals(new RoomConfig(true, true), room.config(), "config");
        assertEquals(List.of("tool.navigator", "tool.projectexplorer", "tool.errorlog", "tool.console"),
                room.defaultToolIds(), "default tool ids");

        AxtScene scene = new AxtScene("workverse");
        room.contributeScene(scene);
        String js = scene.buildScript();
        assertTrue(js.contains(JavaRoom.MARKER), js);
        assertTrue(js.contains(JavaRoom.MARKER_FLOOR), js);
        assertTrue(js.contains(JavaRoom.MARKER_DESK), js);
        assertTrue(js.contains("workverse-room-floor"), js);
        assertTrue(js.contains("workverse-room-desk"), js);
        assertEquals(js, snapshot(room), "deterministic scene markers");
    }

    public static void testRoomDiscoveryTeleportAndScene() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("java-room-test");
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
            Path javaDir = temp.resolve("example.room.java");
            Files.createDirectories(javaDir);
            Files.copy(Path.of("plugins", "examples", "room-java", "src", "main", "plugin", "plugin.json"),
                    javaDir.resolve("plugin.json"));

            Path consoleDir = temp.resolve("example.tool.console");
            Files.createDirectories(consoleDir);
            Files.writeString(consoleDir.resolve("plugin.json"), "{"
                    + "\"id\":\"example.tool.console\",\"name\":\"Console\",\"version\":\"0.1.0\",\"autoStart\":true,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usages\":[{\"usagePoint\":\"" + WellKnownUsagePoints.VIRTUAL_TOOL + "\","
                    + "\"class\":\"" + TestConsoleTool.class.getName() + "\"}]}\n");

            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            voyager.start(props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");
            assertEquals(List.of(JavaRoom.ID),
                    service.rooms().stream().map(r -> r.id()).toList(), "room in teleport list");
            assertEquals(JavaRoom.DISPLAY_NAME, findRoom(service, JavaRoom.ID).displayName(), "display name");
            assertFalse(service.currentRoomId().equals(JavaRoom.ID), "starts in default room");

            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();
            String before = httpGet(base + "workverse/scene");
            assertFalse(before.contains(JavaRoom.MARKER), "room markers absent before teleport");

            service.teleport(JavaRoom.ID);
            assertEquals(JavaRoom.ID, service.currentRoomId(), "teleported to Java room");
            assertEquals(List.of("tool.console"), service.listTools(JavaRoom.ID),
                    "only present default tools applied");
            String scene = httpGet(base + "workverse/scene");
            assertTrue(scene.contains(JavaRoom.MARKER), scene);
            assertTrue(scene.contains(JavaRoom.MARKER_FLOOR), scene);
            assertTrue(scene.contains(JavaRoom.MARKER_DESK), scene);
            assertTrue(scene.contains("room:walls"), "walls emitted");
            assertTrue(scene.contains("room:desk"), "desk emitted");
            assertTrue(scene.contains("workverse:tool:tool.console"), "default tool emitted");
            assertEquals(scene, service.assembleScene(), "stable scene snapshot");
        } finally {
            if (voyager != null) {
                for (String id : List.of("example.tool.console", "example.room.java", "syzygy.workverse",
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

    private static String snapshot(JavaRoom room) {
        AxtScene scene = new AxtScene("workverse");
        room.contributeScene(scene);
        return scene.buildScript();
    }

    private static org.syzygy.workverse.VirtualRoom findRoom(WorkVerseService service, String id) {
        for (org.syzygy.workverse.VirtualRoom room : service.rooms()) {
            if (room.id().equals(id)) return room;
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
