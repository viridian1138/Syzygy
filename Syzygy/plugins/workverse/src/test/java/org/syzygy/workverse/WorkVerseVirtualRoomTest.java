/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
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
import java.util.Map;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.workverse.VirtualRoom;
import org.syzygy.workverse.WorkVerseService;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.UsageRegistryImpl;
import org.syzygy.voyager.Voyager;

public final class WorkVerseVirtualRoomTest {
    private WorkVerseVirtualRoomTest() {}

    public static void testRoomRegistryOrderAndUsageListenerFires() {
        UsageRegistryImpl usageRegistry = new UsageRegistryImpl();
        usageRegistry.setInstantiator(usage -> Class.forName(usage.className())
                .getDeclaredConstructor().newInstance());

        RoomRegistry rooms = new RoomRegistry(usageRegistry);
        int[] changes = {0};
        rooms.addRoomsChangedListener(() -> changes[0]++);
        assertTrue(rooms.rooms().isEmpty(), "initially empty");

        Usage studio = usage(SampleVirtualRoom.class.getName(), "room-studio");
        Usage alpha = usage(SecondSampleVirtualRoom.class.getName(), "room-alpha");
        usageRegistry.registerPlugin("room-studio", List.of(), List.of(studio));
        assertEquals(1, changes[0], "listener fired on add");
        assertEquals(List.of(SampleVirtualRoom.ID), ids(rooms.rooms()), "studio added");

        usageRegistry.registerPlugin("room-alpha", List.of(), List.of(alpha));
        assertEquals(2, changes[0], "listener fired on second add");
        assertEquals(List.of(SecondSampleVirtualRoom.ID, SampleVirtualRoom.ID),
                ids(rooms.rooms()), "sorted by display name then id");

        usageRegistry.unregisterPlugin("room-studio");
        assertEquals(3, changes[0], "listener fired on remove");
        assertEquals(List.of(SecondSampleVirtualRoom.ID), ids(rooms.rooms()), "studio removed");
        assertNull(rooms.find(SampleVirtualRoom.ID), "studio lookup null");
        assertNotNull(rooms.find(SecondSampleVirtualRoom.ID), "alpha lookup present");
        rooms.close();
        usageRegistry.unregisterPlugin("room-alpha");
        assertEquals(3, changes[0], "listener no longer fires after close");
    }

    public static void testTeleportToPresentAndUnknownRoom() {
        UsageRegistryImpl usageRegistry = new UsageRegistryImpl();
        usageRegistry.setInstantiator(usage -> Class.forName(usage.className())
                .getDeclaredConstructor().newInstance());
        usageRegistry.registerPlugin("room-studio", List.of(),
                List.of(usage(SampleVirtualRoom.class.getName(), "room-studio")));
        usageRegistry.registerPlugin("room-alpha", List.of(),
                List.of(usage(SecondSampleVirtualRoom.class.getName(), "room-alpha")));

        RoomRegistry rooms = new RoomRegistry(usageRegistry);
        WorkVerseServiceImpl service = new WorkVerseServiceImpl();
        service.attachRoomRegistry(rooms);
        assertEquals(WorkVerseServiceImpl.DEFAULT_ROOM_ID, service.currentRoomId(), "starts at default");
        assertNull(service.currentRoom(), "no virtual room selected");

        service.teleport(SampleVirtualRoom.ID);
        assertEquals(SampleVirtualRoom.ID, service.currentRoomId(), "teleported to studio");
        assertNotNull(service.currentRoom(), "current room present");
        assertEquals(new org.syzygy.workverse.RoomConfig(true, true),
                service.currentRoom().config(), "room config");
        String scene = service.assembleScene();
        assertTrue(scene.contains(SampleVirtualRoom.MARKER), scene);
        assertTrue(scene.contains("room:walls"), scene);
        assertTrue(scene.contains("room:desk"), scene);
        assertTrue(scene.contains("scene.userData.rooms = ["), scene);
        assertTrue(scene.contains("\"id\":\"studio-b\""), scene);
        assertTrue(scene.contains(WorkVerseServiceImpl.MARKER_TELEPORT), scene);

        service.teleport(SecondSampleVirtualRoom.ID);
        assertEquals(SecondSampleVirtualRoom.ID, service.currentRoomId(), "teleported to alpha");
        String alphaScene = service.assembleScene();
        assertTrue(alphaScene.contains(SecondSampleVirtualRoom.MARKER), alphaScene);
        assertFalse(alphaScene.contains(SampleVirtualRoom.MARKER), alphaScene);

        try {
            service.teleport("missing-room");
            throw new AssertionError("expected teleport failure");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("Unknown room: missing-room"), e.getMessage());
        }
        assertEquals(SecondSampleVirtualRoom.ID, service.currentRoomId(), "no state change on failure");

        try {
            service.setCurrentRoom("missing-room");
            throw new AssertionError("expected setCurrentRoom failure");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("Unknown room: missing-room"), e.getMessage());
        }
        assertEquals(SecondSampleVirtualRoom.ID, service.currentRoomId(), "still unchanged");
        rooms.close();
    }

    public static void testDynamicRoomPluginStartStopUpdatesRegistryAndScene() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-room-test");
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
            Path roomDir = temp.resolve("test-room");
            Files.createDirectories(roomDir);
            Files.writeString(roomDir.resolve("plugin.json"), "{"
                    + "\"id\":\"test-room\",\"name\":\"Test Room\",\"version\":\"0.1.0\",\"autoStart\":true,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usages\":[{\"usagePoint\":\"syzygy.workverse.virtualroom\","
                    + "\"class\":\"org.syzygy.workverse.SampleVirtualRoom\"}]}\n");
            Path roomDir2 = temp.resolve("test-room2");
            Files.createDirectories(roomDir2);
            Files.writeString(roomDir2.resolve("plugin.json"), "{"
                    + "\"id\":\"test-room2\",\"name\":\"Test Room 2\",\"version\":\"0.1.0\",\"autoStart\":true,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usages\":[{\"usagePoint\":\"syzygy.workverse.virtualroom\","
                    + "\"class\":\"org.syzygy.workverse.SecondSampleVirtualRoom\"}]}\n");

            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            UsageRegistryImpl registry = voyager.usageRegistry();
            int roomListenersBefore = registry.listenerCount(WorkVersePlugin.ROOM_USAGE_POINT);
            int toolListenersBefore = registry.listenerCount(WorkVersePlugin.TOOL_USAGE_POINT);
            voyager.start(props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");
            assertEquals(roomListenersBefore + 1, registry.listenerCount(WorkVersePlugin.ROOM_USAGE_POINT),
                    "room listener registered on start");
            assertEquals(toolListenersBefore + 1, registry.listenerCount(WorkVersePlugin.TOOL_USAGE_POINT),
                    "tool listener registered on start");
            assertEquals(List.of(SecondSampleVirtualRoom.ID, SampleVirtualRoom.ID),
                    ids(service.rooms()), "rooms discovered on start");
            HttpService http = voyager.serviceRegistry().get(HttpService.class);
            String base = http.getBaseUrl();
            service.teleport(SampleVirtualRoom.ID);
            assertTrue(httpGet(base + "workverse/scene", "GET", null).body.contains(SampleVirtualRoom.MARKER),
                    "room contribution in scene");

            voyager.stopPlugin("test-room");
            assertEquals(List.of(SecondSampleVirtualRoom.ID), ids(service.rooms()), "stopped room removed");
            assertEquals(SecondSampleVirtualRoom.ID, service.currentRoomId(),
                    "current room falls back when its plugin stops");
            String sceneAfterStop = httpGet(base + "workverse/scene", "GET", null).body;
            assertFalse(sceneAfterStop.contains(SampleVirtualRoom.MARKER), "contribution removed from scene");
            assertTrue(sceneAfterStop.contains(SecondSampleVirtualRoom.MARKER), "fallback room in scene");
            assertTrue(sceneAfterStop.contains("scene.userData.currentRoom = \""
                    + SecondSampleVirtualRoom.ID + "\";"), "scene reflects fallback room");

            voyager.startPlugin("test-room");
            assertEquals(List.of(SecondSampleVirtualRoom.ID, SampleVirtualRoom.ID),
                    ids(service.rooms()), "room rediscovered on restart");

            voyager.stopPlugin("test-room");
            voyager.stopPlugin("test-room2");
            voyager.stopPlugin("syzygy.workverse");
            assertEquals(roomListenersBefore, registry.listenerCount(WorkVersePlugin.ROOM_USAGE_POINT),
                    "room listener removed on workverse stop");
            assertEquals(toolListenersBefore, registry.listenerCount(WorkVersePlugin.TOOL_USAGE_POINT),
                    "tool listener removed on workverse stop");
        } finally {
            if (voyager != null) {
                for (String id : List.of("test-room2", "test-room", "syzygy.workverse", "syzygy.wnf",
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

    public static void testRoomsEndpointAndTeleportEvent() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-endpoint-test");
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
            Path roomDir = temp.resolve("test-room");
            Files.createDirectories(roomDir);
            Files.writeString(roomDir.resolve("plugin.json"), "{"
                    + "\"id\":\"test-room\",\"name\":\"Test Room\",\"version\":\"0.1.0\",\"autoStart\":true,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usages\":[{\"usagePoint\":\"syzygy.workverse.virtualroom\","
                    + "\"class\":\"org.syzygy.workverse.SampleVirtualRoom\"}]}\n");

            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            voyager.start(props);
            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();

            HttpResult rooms = httpGet(base + "workverse/rooms", "GET", null);
            assertEquals(200, rooms.status, rooms.body);
            assertTrue(rooms.body.contains("\"id\":\"studio-b\""), rooms.body);
            assertTrue(rooms.body.contains("\"displayName\":\"Studio B\""), rooms.body);
            assertTrue(rooms.body.contains("\"currentRoom\":\"default\""), rooms.body);

            HttpResult page = httpGet(base + "workverse", "GET", null);
            assertEquals(200, page.status, page.body);
            assertTrue(page.body.contains("workverse-room-select"), page.body);
            assertTrue(page.body.contains("/workverse/rooms"), page.body);

            HttpResult teleport = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-teleport\",\"target\":\"workverseTeleport\","
                    + "\"payload\":{\"targetRoom\":\"studio-b\"}}");
            assertEquals(200, teleport.status, teleport.body);
            assertTrue(teleport.body.contains("\"ok\":true"), teleport.body);
            assertTrue(teleport.body.contains("\"currentRoom\":\"studio-b\""), teleport.body);

            HttpResult unknown = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-teleport\",\"target\":\"workverseTeleport\","
                    + "\"payload\":{\"targetRoom\":\"nope\"}}");
            assertEquals(200, unknown.status, unknown.body);
            assertTrue(unknown.body.contains("\"ok\":false"), unknown.body);
            assertTrue(unknown.body.contains("Unknown room: nope"), unknown.body);
            assertTrue(unknown.body.contains("\"currentRoom\":\"studio-b\""), unknown.body);
        } finally {
            if (voyager != null) {
                for (String id : List.of("test-room", "syzygy.workverse", "syzygy.wnf",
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

    private static Usage usage(String className, String providerId) {
        return new Usage(providerId + "#0", WellKnownUsagePoints.VIRTUAL_ROOM,
                className, Map.of(), providerId);
    }

    private static List<String> ids(List<VirtualRoom> rooms) {
        return rooms.stream().map(VirtualRoom::id).toList();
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
