/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.example.tool.errorlog;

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
import org.syzygy.core.ErrorLogService;
import org.syzygy.core.GlobalProperties;
import org.syzygy.core.InMemoryErrorLogService;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.Voyager;
import org.syzygy.workverse.VirtualTool;
import org.syzygy.workverse.WorkVerseService;
import org.syzygy.workverse.WorkVerseServiceImpl;

public final class ErrorLogToolTest {
    private ErrorLogToolTest() {}

    public static void testPanelModelAndSnapshot() {
        InMemoryErrorLogService log = new InMemoryErrorLogService();
        ErrorLogTool tool = new ErrorLogTool(log);
        assertEquals(ErrorLogTool.ID, tool.id(), "id");
        assertEquals(ErrorLogTool.TITLE, tool.title(), "title");
        assertTrue(tool.is2D(), "is2D");

        ErrorLogTool.PanelModel empty = tool.panelModel();
        assertEquals(ErrorLogTool.PANEL_MARKER, empty.marker(), "marker");
        assertEquals(List.of(), empty.entries(), "empty entries");
        assertEquals("ERROR_LOG\nError Log\n", empty.snapshot(), "empty snapshot");
        assertTrue(panelScript(tool).contains(ErrorLogTool.EMPTY_STATE), "empty state in panel");

        log.append("first error: boom");
        log.append("second error: timeout");
        ErrorLogTool.PanelModel model = tool.panelModel();
        assertEquals(List.of("first error: boom", "second error: timeout"), model.entries(), "entries");
        assertTrue(model.snapshot().contains("first error: boom"), "snapshot contains first entry");
        assertTrue(model.snapshot().contains("second error: timeout"), "snapshot contains second entry");
        assertEquals(model.snapshot(), tool.panelModel().snapshot(), "deterministic panel model");
        assertEquals(model.snapshot(), new ErrorLogTool(log).panelModel().snapshot(), "stable across instances");
    }

    public static void testPanelSceneMarkerAndSelectableText() {
        InMemoryErrorLogService log = new InMemoryErrorLogService();
        log.append("compile failed");
        ErrorLogTool tool = new ErrorLogTool(log);
        String js = panelScript(tool);
        assertTrue(js.contains(ErrorLogTool.PANEL_MARKER), js);
        assertTrue(js.contains(ErrorLogTool.PANEL_ID), js);
        assertTrue(js.contains("compile failed"), js);
        assertTrue(js.contains("axt-selectable-text"), js);
        assertTrue(js.contains("expansionFactor"), js);
        assertTrue(js.contains("setSelected"), js);
        assertTrue(js.contains("selectstart"), js);
        assertEquals(js, panelScript(tool), "deterministic panel scene");
    }

    public static void testDiscoveryAddToRoomAndLiveUpdates() throws Exception {
        ErrorLogService shared = ErrorLogService.shared();
        if (shared instanceof InMemoryErrorLogService inMemory) {
            inMemory.clear();
        }
        shared.append("initial error");

        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("error-log-tool-test");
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
            Path toolDir = temp.resolve("example.tool.errorlog");
            Files.createDirectories(toolDir);
            Files.copy(Path.of("plugins", "examples", "tool-errorlog", "src", "main", "plugin", "plugin.json"),
                    toolDir.resolve("plugin.json"));

            System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
            props.set(Voyager.PLUGINS_DIR_PROPERTY, temp.toString());
            props.set(GlobalProperties.PORT_KEY, "0");

            voyager = new Voyager();
            voyager.start(props);
            assertNotNull(voyager.serviceRegistry().get(ErrorLogService.class), "ErrorLogService registered");
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");

            VirtualTool tool = null;
            for (VirtualTool candidate : service.availableTools()) {
                if (ErrorLogTool.ID.equals(candidate.id())) {
                    tool = candidate;
                }
            }
            assertNotNull(tool, "Error Log tool discovered");
            assertEquals(ErrorLogTool.TITLE, tool.title(), "title");
            assertTrue(tool.is2D(), "2D tool");

            service.addTool(WorkVerseServiceImpl.DEFAULT_ROOM_ID, ErrorLogTool.ID);
            assertTrue(service.listTools(WorkVerseServiceImpl.DEFAULT_ROOM_ID).contains(ErrorLogTool.ID),
                    "tool added to room");

            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();
            String scene = httpGet(base + "workverse/scene");
            assertTrue(scene.contains(ErrorLogTool.PANEL_MARKER), scene);
            assertTrue(scene.contains("workverse:tool2d:" + ErrorLogTool.ID), scene);
            assertTrue(scene.contains("initial error"), scene);
            assertEquals(scene, service.assembleScene(), "stable scene snapshot");

            shared.append("late error: disk full");
            String updated = httpGet(base + "workverse/scene");
            assertTrue(updated.contains("late error: disk full"), updated);
            assertFalse(updated.equals(scene), "scene updates on append");
            assertEquals(updated, service.assembleScene(), "updated scene snapshot");
        } finally {
            if (voyager != null) {
                for (String id : List.of("example.tool.errorlog", "syzygy.workverse", "syzygy.wnf",
                        "syzygy.axt", "syzygy.socketservices")) {
                    try { voyager.stopPlugin(id); } catch (Exception ignored) { }
                }
            }
            if (shared instanceof InMemoryErrorLogService inMemory) {
                inMemory.clear();
            }
            if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    private static String panelScript(ErrorLogTool tool) {
        AxtScene roomScene = new AxtScene("workverse");
        AxtScene toolScene = new AxtScene("workverse");
        tool.contributeScene(roomScene, toolScene);
        return toolScene.buildScript();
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
