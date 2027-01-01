/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.syzygy.axt.controller.AxtControllerInteraction;
import org.syzygy.core.GlobalProperties;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.Voyager;
import org.syzygy.workverse.WorkVerseService;

public final class WorkVerseControllerTest {
    private WorkVerseControllerTest() {}

    public static void testWorkverseControllerRaysAndTeleportButton() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-controller-test");
        Voyager voyager = null;
        AxtControllerInteraction.global().clear();
        try {
            for (String plugin : List.of("core", "socketservices", "axt", "wnf", "workverse", "example.room.java")) {
                String id = switch (plugin) {
                    case "core" -> "syzygy.core";
                    case "example.room.java" -> "example.room.java";
                    default -> "syzygy." + plugin;
                };
                Path dir = temp.resolve(id);
                Files.createDirectories(dir);
                Path source = "core".equals(plugin)
                        ? Path.of("syzygy-core", "src", "main", "plugin", "plugin.json")
                        : "example.room.java".equals(plugin)
                                ? Path.of("plugins", "examples", "room-java", "src", "main", "plugin", "plugin.json")
                                : Path.of("plugins", plugin, "src", "main", "plugin", "plugin.json");
                Files.copy(source, dir.resolve("plugin.json"));
            }
            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            List<String> started = voyager.start(props);
            assertTrue(started.contains("syzygy.workverse"), started.toString());
            assertTrue(started.contains("syzygy.axt"), started.toString());
            assertTrue(started.contains("example.room.java"), started.toString());

            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService not registered");
            HttpService http = voyager.serviceRegistry().get(HttpService.class);
            assertNotNull(http, "HttpService not registered");
            String base = http.getBaseUrl();

            HttpResult scene = request("GET", base + "workverse/scene", null);
            assertEquals(200, scene.status);
            assertTrue(scene.body.contains("tmpObj.workverse.controller0"), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.controller1"), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.pickRay0"), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.pickRay1"), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.workverseTeleport"), scene.body);

            HttpResult page = request("GET", base + "workverse", null);
            assertEquals(200, page.status);
            assertTrue(page.body.contains("/axt/controller-update"), page.body);
            assertTrue(page.body.contains("AXT.applyUpdateScript"), page.body);
            assertTrue(page.body.contains("loadedRoom !== data.currentRoom"), page.body);

            HttpResult connect = request("POST", base + "axt/event",
                    "{\"type\":\"controller-connect\",\"target\":\"controller-0\","
                            + "\"payload\":{\"hand\":\"left\",\"index\":0}}");
            assertEquals(200, connect.status);
            String connectedScript = drainUpdates(base);
            assertTrue(connectedScript.contains("if (tmpObj.workverse)"), connectedScript);
            assertTrue(connectedScript.contains("if (tmpObj.artScene)"), connectedScript);
            assertTrue(connectedScript.contains("tmpObj.workverse.controller0.visible = true;"), connectedScript);
            assertTrue(connectedScript.contains("tmpObj.workverse.pickRay0.visible = true;"), connectedScript);

            HttpResult move = request("POST", base + "axt/event",
                    "{\"type\":\"controller-move\",\"target\":\"controller-0\","
                            + "\"payload\":{\"hand\":\"left\",\"index\":0,\"position\":[0,1.4,-1],"
                            + "\"rotation\":[0,0,0],\"designated\":\"workverseTeleport\"}}");
            assertEquals(200, move.status);
            String movedScript = drainUpdates(base);
            assertTrue(movedScript.contains("tmpObj.workverse.controller0.position.set(0, 1.4, -1);"), movedScript);
            assertTrue(movedScript.contains("tmpObj.workverse.pickRay0.userData.designated = \"workverseTeleport\";"),
                    movedScript);
            assertTrue(movedScript.contains("tmpObj.workverse.workverseTeleport.userData.setState(\"hover\");"),
                    movedScript);

            HttpResult down = request("POST", base + "axt/event",
                    "{\"type\":\"trigger-down\",\"target\":\"controller-0\","
                            + "\"payload\":{\"hand\":\"left\",\"index\":0,\"designated\":\"workverseTeleport\"}}");
            assertEquals(200, down.status);
            String downScript = drainUpdates(base);
            assertTrue(downScript.contains("tmpObj.workverse.workverseTeleport.userData.setState(\"press\");"),
                    downScript);

            String beforeRoom = service.currentRoomId();
            HttpResult up = request("POST", base + "axt/event",
                    "{\"type\":\"trigger-up\",\"target\":\"controller-0\","
                            + "\"payload\":{\"hand\":\"left\",\"index\":0,\"designated\":\"workverseTeleport\"}}");
            assertEquals(200, up.status);
            String upScript = drainUpdates(base);
            assertTrue(upScript.contains("tmpObj.workverse.workverseTeleport.userData.setState(\"select\");"),
                    upScript);
            assertFalse(beforeRoom.equals(service.currentRoomId()), "teleport button click should change room");
            assertEquals("room.java", service.currentRoomId());

            HttpResult rooms = request("GET", base + "workverse/rooms", null);
            assertEquals(200, rooms.status);
            assertTrue(rooms.body.contains("\"currentRoom\":\"room.java\""), rooms.body);
        } finally {
            AxtControllerInteraction.global().clear();
            if (voyager != null) {
                for (String id : List.of("example.room.java", "syzygy.workverse", "syzygy.wnf",
                        "syzygy.axt", "syzygy.socketservices")) {
                    try { voyager.stopPlugin(id); } catch (Exception ignored) { }
                }
            }
            if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    private static String drainUpdates(String base) throws Exception {
        HttpResult result = request("GET", base + "axt/controller-update", null);
        assertEquals(200, result.status);
        return result.body;
    }

    private static HttpResult request(String method, String url, String body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        if (body != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        int status = conn.getResponseCode();
        InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String text = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        String contentType = conn.getHeaderField("Content-Type");
        conn.disconnect();
        return new HttpResult(status, contentType, text);
    }

    private static void deleteTree(Path root) throws Exception {
        if (root == null || !Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
            for (Path p : paths) Files.deleteIfExists(p);
        }
    }

    private static final class HttpResult {
        final int status;
        final String contentType;
        final String body;
        HttpResult(int status, String contentType, String body) {
            this.status = status; this.contentType = contentType; this.body = body;
        }
    }
}
