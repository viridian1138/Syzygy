/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertNull;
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

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.workverse.WorkVerseService;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.Voyager;

public final class WorkVerseCoreTest {
    private WorkVerseCoreTest() {}

    public static void testDefaultSceneSnapshotStableAndMarkers() {
        WorkVerseServiceImpl service = new WorkVerseServiceImpl();
        assertTrue(service.rooms().isEmpty(), "empty room registry");
        assertTrue(service.tools().isEmpty(), "empty tool registry");
        assertEquals(WorkVerseServiceImpl.DEFAULT_ROOM_ID, service.currentRoomId());

        String first = service.assembleScene();
        assertEquals(first, service.assembleScene(), "stable default scene snapshot");
        assertTrue(first.contains(WorkVerseServiceImpl.MARKER_SCENE), first);
        assertTrue(first.contains(WorkVerseServiceImpl.MARKER_ROOM_PREFIX + "default"), first);
        assertTrue(first.contains(WorkVerseServiceImpl.MARKER_TELEPORT), first);
        assertTrue(first.contains("workverseTeleport.userData.kind = \"workverse-teleport\";"), first);
        assertTrue(first.contains("AXT.postEventTo(\"/workverse/event\""), first);
        assertTrue(first.contains("room-floor"), first);
        assertTrue(first.contains("tmpObj.workverse.controller0"), first);
        assertTrue(first.contains("tmpObj.workverse.controller1"), first);
        assertTrue(first.contains("tmpObj.workverse.pickRay0"), first);
        assertTrue(first.contains("tmpObj.workverse.pickRay1"), first);

        service.registerRoom("office", "Office");
        service.registerRoom("studio", "Studio");
        service.registerTool("whiteboard", "Whiteboard");
        service.teleport(WorkVerseService.TELEPORT_ROOM_ID);
        assertEquals("office", service.currentRoomId());
        String updated = service.assembleScene();
        assertTrue(updated.contains(WorkVerseServiceImpl.MARKER_TOOL_PREFIX + "whiteboard"), updated);
        assertTrue(updated.contains("workverseTool_whiteboard"), updated);
    }

    public static void testPluginStartsServesSceneAndStopRemovesContent() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-test-plugins");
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
            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            List<String> started = voyager.start(props);
            assertTrue(started.contains("syzygy.workverse"), started.toString());

            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService not registered");
            assertEquals(WorkVerseServiceImpl.DEFAULT_ROOM_ID, service.currentRoomId());
            assertNotNull(voyager.serviceRegistry().get(org.syzygy.core.usage.UsageRegistry.class));
            assertTrue(voyager.usageRegistry().getUsagePointIds().contains(WellKnownUsagePoints.VIRTUAL_ROOM));

            HttpService http = voyager.serviceRegistry().get(HttpService.class);
            assertNotNull(http, "HttpService not registered");
            String base = http.getBaseUrl();

            HttpResult scene = httpGet(base + "workverse/scene", "GET", null);
            assertEquals(200, scene.status);
            assertTrue(scene.contentType.contains("javascript"), scene.contentType);
            assertTrue(scene.body.contains(WorkVerseServiceImpl.MARKER_SCENE), scene.body);
            assertTrue(scene.body.contains(WorkVerseServiceImpl.MARKER_TELEPORT), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.controller0"), scene.body);
            assertTrue(scene.body.contains("tmpObj.workverse.pickRay0"), scene.body);
            assertEquals(scene.body, httpGet(base + "workverse/scene", "GET", null).body);

            HttpResult page = httpGet(base + "workverse", "GET", null);
            assertEquals(200, page.status);
            assertTrue(page.contentType.contains("html"), page.contentType);
            assertTrue(page.body.contains("Enter VR"), page.body);
            assertTrue(page.body.contains("WebXR browser"), page.body);
            assertTrue(page.body.contains("/workverse/scene"), page.body);
            assertTrue(page.body.contains("/axt/controller-update"), page.body);
            assertTrue(page.body.contains("AXT.applyUpdateScript"), page.body);

            HttpResult teleport = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-teleport\",\"target\":\"workverseTeleport\",\"payload\":{}}");
            assertEquals(200, teleport.status);
            assertTrue(teleport.body.contains("\"ok\":true"), teleport.body);

            voyager.stopPlugin("syzygy.workverse");
            assertNull(voyager.serviceRegistry().get(WorkVerseService.class));
            HttpResult afterStop = httpGet(base + "workverse/scene", "GET", null);
            assertEquals(404, afterStop.status);
            assertEquals(404, httpGet(base + "workverse", "GET", null).status);
        } finally {
            if (voyager != null) {
                for (String id : List.of("syzygy.workverse", "syzygy.wnf", "syzygy.axt", "syzygy.socketservices")) {
                    try { voyager.stopPlugin(id); } catch (Exception ignored) { }
                }
            }
            if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    private static HttpResult httpGet(String url, String method, String body) throws Exception {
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
