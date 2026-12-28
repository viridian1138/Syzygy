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
import java.util.Map;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.core.workverse.VirtualTool;
import org.syzygy.core.workverse.WorkVerseService;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.UsageRegistryImpl;
import org.syzygy.voyager.Voyager;

public final class WorkVerseVirtualToolTest {
    private WorkVerseVirtualToolTest() {}

    public static void testToolRegistryOrderAndUsageListenerFires() {
        UsageRegistryImpl usageRegistry = usageRegistry();
        ToolRegistry tools = new ToolRegistry(usageRegistry);
        int[] changes = {0};
        tools.addToolsChangedListener(() -> changes[0]++);
        assertTrue(tools.availableTools().isEmpty(), "initially empty");

        usageRegistry.registerPlugin("tool-2d", List.of(),
                List.of(usage(SampleVirtualTool2D.class.getName(), "tool-2d")));
        assertEquals(1, changes[0], "listener fired on add");
        assertEquals(List.of(SampleVirtualTool2D.ID), ids(tools.availableTools()), "2d added");

        usageRegistry.registerPlugin("tool-3d", List.of(),
                List.of(usage(SampleVirtualTool3D.class.getName(), "tool-3d")));
        assertEquals(2, changes[0], "listener fired on second add");
        assertEquals(List.of(SampleVirtualTool3D.ID, SampleVirtualTool2D.ID),
                ids(tools.availableTools()), "sorted by title then id");

        usageRegistry.unregisterPlugin("tool-2d");
        assertEquals(3, changes[0], "listener fired on remove");
        assertEquals(List.of(SampleVirtualTool3D.ID), ids(tools.availableTools()), "2d removed");
        assertNotNull(tools.find(SampleVirtualTool3D.ID), "3d lookup present");
        assertTrue(tools.find(SampleVirtualTool2D.ID) == null, "2d lookup null");
        tools.close();
        usageRegistry.unregisterPlugin("tool-3d");
        assertEquals(3, changes[0], "listener no longer fires after close");
    }

    public static void testAddRemoveToolMembershipAndUnknownIds() {
        UsageRegistryImpl usageRegistry = usageRegistry();
        usageRegistry.registerPlugin("tool-2d", List.of(),
                List.of(usage(SampleVirtualTool2D.class.getName(), "tool-2d")));
        usageRegistry.registerPlugin("tool-3d", List.of(),
                List.of(usage(SampleVirtualTool3D.class.getName(), "tool-3d")));
        ToolRegistry toolRegistry = new ToolRegistry(usageRegistry);
        WorkVerseServiceImpl service = new WorkVerseServiceImpl();
        service.attachToolRegistry(toolRegistry);
        service.registerRoom("office", "Office");
        assertEquals(List.of(SampleVirtualTool3D.ID, SampleVirtualTool2D.ID),
                ids(service.availableTools()), "available tools sorted");
        assertTrue(service.listTools("office").isEmpty(), "no room tools initially");

        service.addTool("office", SampleVirtualTool2D.ID);
        service.addTool("office", SampleVirtualTool3D.ID);
        assertEquals(List.of(SampleVirtualTool3D.ID, SampleVirtualTool2D.ID),
                service.listTools("office"), "room tools sorted by title then id");

        service.removeTool("office", SampleVirtualTool3D.ID);
        assertEquals(List.of(SampleVirtualTool2D.ID), service.listTools("office"), "3d removed from room");

        assertError(() -> service.addTool("office", "nope"), "Unknown tool: nope");
        assertError(() -> service.addTool("missing", SampleVirtualTool2D.ID), "Unknown room: missing");
        assertError(() -> service.removeTool("missing", SampleVirtualTool2D.ID), "Unknown room: missing");
        assertError(() -> service.removeTool("office", "nope"), "Unknown tool: nope");
        assertError(() -> service.listTools("missing"), "Unknown room: missing");
        assertEquals(List.of(SampleVirtualTool2D.ID), service.listTools("office"), "no state change on failures");
        toolRegistry.close();
    }

    public static void testTwoDAndThreeDToolSceneMarkers() {
        UsageRegistryImpl usageRegistry = usageRegistry();
        usageRegistry.registerPlugin("tool-2d", List.of(),
                List.of(usage(SampleVirtualTool2D.class.getName(), "tool-2d")));
        usageRegistry.registerPlugin("tool-3d", List.of(),
                List.of(usage(SampleVirtualTool3D.class.getName(), "tool-3d")));
        ToolRegistry toolRegistry = new ToolRegistry(usageRegistry);
        WorkVerseServiceImpl service = new WorkVerseServiceImpl();
        service.attachToolRegistry(toolRegistry);
        service.addTool(WorkVerseServiceImpl.DEFAULT_ROOM_ID, SampleVirtualTool2D.ID);
        service.addTool(WorkVerseServiceImpl.DEFAULT_ROOM_ID, SampleVirtualTool3D.ID);

        String scene = service.assembleScene();
        assertEquals(scene, service.assembleScene(), "stable deterministic scene");
        assertTrue(scene.contains(WorkVerseServiceImpl.MARKER_TOOL_PREFIX + SampleVirtualTool2D.ID), scene);
        assertTrue(scene.contains(WorkVerseServiceImpl.MARKER_TOOL_2D_PREFIX + SampleVirtualTool2D.ID), scene);
        assertTrue(scene.contains(WorkVerseServiceImpl.MARKER_TOOL_3D_PREFIX + SampleVirtualTool3D.ID), scene);
        assertTrue(scene.contains(SampleVirtualTool2D.MARKER), scene);
        assertTrue(scene.contains(SampleVirtualTool3D.MARKER), scene);
        assertTrue(scene.contains("workverseTool_notes2d.userData.is2D = true;"), scene);
        assertTrue(scene.contains("workverseTool_globe3d.userData.is2D = false;"), scene);
        assertTrue(scene.contains("scene.userData.roomTools = [\"globe3d\",\"notes2d\"];"), scene);
        assertTrue(scene.contains("workverse:teleport"), scene);
        toolRegistry.close();
    }

    public static void testDynamicToolPluginStartStopUpdatesAvailableToolsAndMembership() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-tool-test");
        Voyager voyager = null;
        try {
            voyager = startWithToolPlugin(temp, props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");
            assertEquals(List.of(SampleVirtualTool3D.ID), ids(service.availableTools()), "tool discovered on start");
            service.addTool(WorkVerseServiceImpl.DEFAULT_ROOM_ID, SampleVirtualTool3D.ID);
            assertEquals(List.of(SampleVirtualTool3D.ID),
                    service.listTools(WorkVerseServiceImpl.DEFAULT_ROOM_ID), "tool assigned to room");
            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();
            assertTrue(httpGet(base + "workverse/scene", "GET", null).body
                    .contains(WorkVerseServiceImpl.MARKER_TOOL_3D_PREFIX + SampleVirtualTool3D.ID),
                    "3d marker in scene");

            voyager.stopPlugin("test-tool");
            assertTrue(service.availableTools().isEmpty(), "tool removed on stop");
            assertTrue(service.listTools(WorkVerseServiceImpl.DEFAULT_ROOM_ID).isEmpty(),
                    "membership pruned when tool stops");
            assertFalse(httpGet(base + "workverse/scene", "GET", null).body
                    .contains(WorkVerseServiceImpl.MARKER_TOOL_3D_PREFIX + SampleVirtualTool3D.ID),
                    "3d marker removed from scene");

            voyager.startPlugin("test-tool");
            assertEquals(List.of(SampleVirtualTool3D.ID), ids(service.availableTools()), "tool rediscovered");
        } finally {
            if (voyager != null) stopVoyager(voyager);
            restorePlain(prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    public static void testToolsEndpointAndToolEvents() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-tool-endpoint-test");
        Voyager voyager = null;
        try {
            voyager = startWithToolPlugin(temp, props);
            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();

            HttpResult tools = httpGet(base + "workverse/tools", "GET", null);
            assertEquals(200, tools.status, tools.body);
            assertTrue(tools.body.contains("\"id\":\"globe3d\""), tools.body);
            assertTrue(tools.body.contains("\"is2D\":false"), tools.body);
            assertTrue(tools.body.contains("\"roomTools\":[]"), tools.body);

            HttpResult page = httpGet(base + "workverse", "GET", null);
            assertEquals(200, page.status, page.body);
            assertTrue(page.body.contains("workverse-tools-ui"), page.body);
            assertTrue(page.body.contains("/workverse/tools"), page.body);

            HttpResult added = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-add-tool\",\"target\":\"workverseUI\","
                    + "\"payload\":{\"toolId\":\"globe3d\"}}");
            assertEquals(200, added.status, added.body);
            assertTrue(added.body.contains("\"ok\":true"), added.body);
            assertTrue(added.body.contains("\"roomTools\":[\"globe3d\"]"), "add: " + added.body);

            HttpResult removed = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-remove-tool\",\"target\":\"workverseUI\","
                    + "\"payload\":{\"toolId\":\"globe3d\"}}");
            assertEquals(200, removed.status, removed.body);
            assertTrue(removed.body.contains("\"ok\":true"), removed.body);
            assertTrue(removed.body.contains("\"roomTools\":[]"), "remove: " + removed.body);

            HttpResult unknownTool = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-add-tool\",\"target\":\"workverseUI\","
                    + "\"payload\":{\"toolId\":\"nope\"}}");
            assertTrue(unknownTool.body.contains("\"ok\":false"), "unknownTool: " + unknownTool.body);
            assertTrue(unknownTool.body.contains("Unknown tool: nope"), unknownTool.body);

            HttpResult unknownRoom = httpGet(base + "workverse/event", "POST",
                    "{\"type\":\"workverse-add-tool\",\"target\":\"workverseUI\","
                    + "\"payload\":{\"roomId\":\"missing\",\"toolId\":\"globe3d\"}}");
            assertTrue(unknownRoom.body.contains("\"ok\":false"), "unknownRoom: " + unknownRoom.body);
            assertTrue(unknownRoom.body.contains("Unknown room: missing"), unknownRoom.body);
        } finally {
            if (voyager != null) stopVoyager(voyager);
            restorePlain(prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    private static Voyager startWithToolPlugin(Path temp, GlobalProperties props) throws Exception {
        for (String plugin : List.of("core", "socketservices", "axt", "wnf", "workverse")) {
            String id = "core".equals(plugin) ? "syzygy.core" : "syzygy." + plugin;
            Path dir = temp.resolve(id);
            Files.createDirectories(dir);
            Path source = "core".equals(plugin)
                    ? Path.of("syzygy-core", "src", "main", "plugin", "plugin.json")
                    : Path.of("plugins", plugin, "src", "main", "plugin", "plugin.json");
            Files.copy(source, dir.resolve("plugin.json"));
        }
        Path toolDir = temp.resolve("test-tool");
        Files.createDirectories(toolDir);
        Files.writeString(toolDir.resolve("plugin.json"), "{"
                + "\"id\":\"test-tool\",\"name\":\"Test Tool\",\"version\":\"0.1.0\",\"autoStart\":true,"
                + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                + "\"usages\":[{\"usagePoint\":\"" + WellKnownUsagePoints.VIRTUAL_TOOL + "\","
                + "\"class\":\"org.syzygy.workverse.SampleVirtualTool3D\"}]}\n");

        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
        props.set(GlobalProperties.PORT_KEY, "0");
        Voyager voyager = new Voyager();
        voyager.start(props);
        return voyager;
    }

    private static void stopVoyager(Voyager voyager) {
        for (String id : List.of("test-tool", "syzygy.workverse", "syzygy.wnf",
                "syzygy.axt", "syzygy.socketservices")) {
            try { voyager.stopPlugin(id); } catch (Exception ignored) { }
        }
    }

    private static void restorePlain(String prevPlain) {
        if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
    }

    private static UsageRegistryImpl usageRegistry() {
        UsageRegistryImpl usageRegistry = new UsageRegistryImpl();
        usageRegistry.setInstantiator(usage -> Class.forName(usage.className())
                .getDeclaredConstructor().newInstance());
        return usageRegistry;
    }

    private static Usage usage(String className, String providerId) {
        return new Usage(providerId + "#0", WellKnownUsagePoints.VIRTUAL_TOOL,
                className, Map.of(), providerId);
    }

    private static List<String> ids(List<VirtualTool> tools) {
        return tools.stream().map(VirtualTool::id).toList();
    }

    private static void assertError(Runnable action, String expectedMessage) {
        try {
            action.run();
            throw new AssertionError("expected error containing: " + expectedMessage);
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains(expectedMessage), e.getMessage());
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
