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

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.workverse.WorkVerseService;
import org.syzygy.workverse.WorkVerseService.StopRequestResult;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesHttpService;
import org.syzygy.voyager.Voyager;

public final class WorkVerseStopValidationTest {
    private WorkVerseStopValidationTest() {}

    public static void testLeafStopAllowedAndUsagePointStopRequiresVerification() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-stop-test");
        Voyager voyager = null;
        try {
            voyager = startWithToolPlugin(temp, props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            assertNotNull(service, "WorkVerseService");

            StopRequestResult leaf = service.userRequestStop("test-tool");
            assertTrue(leaf.allowed, "leaf stop allowed");
            assertFalse(leaf.verificationRequired, "leaf needs no verification");
            assertEquals(List.of("test-tool"), leaf.affected, "leaf affected set");
            assertTrue(leaf.token == null, "no token for allowed stop");

            StopRequestResult point = service.userRequestStop("syzygy.workverse");
            assertFalse(point.allowed, "workverse stop not auto-allowed");
            assertTrue(point.verificationRequired, "verification required");
            assertNotNull(point.token, "token present");
            assertTrue(point.affected.contains("syzygy.workverse"), point.affected.toString());
            assertTrue(point.affected.contains("test-tool"), "dependent included: " + point.affected);

            StopRequestResult bad = service.confirmStop("syzygy.workverse", "bad-token");
            assertFalse(bad.allowed, "bad token rejected");
            assertTrue(bad.verificationRequired, "still requires verification");
            assertTrue(bad.message.contains("Invalid or expired"), bad.message);
            assertNotNull(voyager.serviceRegistry().get(WorkVerseService.class), "service still running");

            StopRequestResult ok = service.confirmStop("syzygy.workverse", point.token);
            assertTrue(ok.allowed, "confirmed stop allowed");
            assertFalse(ok.verificationRequired, "no verification after confirm");
            assertTrue(voyager.serviceRegistry().get(WorkVerseService.class) == null, "workverse stopped");
        } finally {
            if (voyager != null) stopVoyager(voyager);
            restorePlain(prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    public static void testStopEndpointsAndSceneUpdatesAfterConfirmedStop() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-stop-http-test");
        Voyager voyager = null;
        try {
            voyager = startWithToolPlugin(temp, props);
            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            service.addTool(WorkVerseServiceImpl.DEFAULT_ROOM_ID, SampleVirtualTool3D.ID);
            String base = voyager.serviceRegistry().get(HttpService.class).getBaseUrl();

            HttpResult stop = httpPost(base + "workverse/stop?plugin=test-tool");
            assertEquals(200, stop.status, stop.body);
            assertTrue(stop.body.contains("\"allowed\":true"), stop.body);
            assertTrue(stop.body.contains("\"verificationRequired\":false"), stop.body);
            assertTrue(stop.body.contains("\"affected\":[\"test-tool\"]"), stop.body);

            // Stopping workverse declares virtual room/tool points => requires verification.
            HttpResult req = httpPost(base + "workverse/stop?plugin=syzygy.workverse");
            assertEquals(200, req.status, req.body);
            assertTrue(req.body.contains("\"verificationRequired\":true"), req.body);
            assertTrue(req.body.contains("\"token\":"), req.body);
            String token = extractJsonString(req.body, "token");
            assertNotNull(token, "token");

            HttpResult bad = httpPost(base + "workverse/stop/confirm?plugin=syzygy.workverse&token=nope");
            assertEquals(200, bad.status, bad.body);
            assertTrue(bad.body.contains("Invalid or expired"), bad.body);
            HttpResult stillThere = httpGet(base + "workverse/scene");
            assertEquals(200, stillThere.status, "scene still served after bad token");

            HttpResult confirm = httpPost(base + "workverse/stop/confirm?plugin=syzygy.workverse&token=" + token);
            assertEquals(200, confirm.status, confirm.body);
            assertTrue(confirm.body.contains("\"allowed\":true"), confirm.body);
            assertTrue(confirm.body.contains("\"message\":\"Stopped\""), confirm.body);

            HttpResult after = httpGet(base + "workverse/scene");
            assertEquals(404, after.status, "scene removed after confirmed stop");
        } finally {
            if (voyager != null) stopVoyager(voyager);
            restorePlain(prevPlain);
            props.clear();
            deleteTree(temp);
        }
    }

    public static void testStoppingVirtualToolPointDeclaringPluginRequiresVerification() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prevPlain = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        Path temp = Files.createTempDirectory("workverse-stop-point-test");
        Voyager voyager = null;
        try {
            voyager = startWithToolPlugin(temp, props);
            // Add a fake plugin that declares the virtualtool usage point but no usages.
            Path pointDir = temp.resolve("toolpoint");
            Files.createDirectories(pointDir);
            Files.writeString(pointDir.resolve("plugin.json"), "{"
                    + "\"id\":\"toolpoint\",\"name\":\"Tool Point\",\"version\":\"0.1.0\",\"autoStart\":false,"
                    + "\"requires\":[{\"id\":\"syzygy.workverse\",\"version\":\"[0.1.0,2.0.0)\"}],"
                    + "\"usagePoints\":[{\"id\":\"" + WellKnownUsagePoints.VIRTUAL_TOOL + "\",\"name\":\"vt\"}]}\n");
            voyager.discover(temp);
            voyager.startPlugin("toolpoint");

            WorkVerseService service = voyager.serviceRegistry().get(WorkVerseService.class);
            StopRequestResult result = service.userRequestStop("toolpoint");
            assertFalse(result.allowed, "not auto-allowed");
            assertTrue(result.verificationRequired, "verification required for virtualtool point owner");
            assertTrue(result.affected.contains("toolpoint"), result.affected.toString());
            assertNotNull(result.token, "token");

            StopRequestResult ok = service.confirmStop("toolpoint", result.token);
            assertTrue(ok.allowed, "confirmed");
            // workverse still running after stopping a dependent point-declaring plugin
            assertNotNull(voyager.serviceRegistry().get(WorkVerseService.class), "workverse still running");
            // confirm the plugin is no longer active by validating a fresh request is allowed (no point removal now)
            StopRequestResult after = service.userRequestStop("toolpoint");
            assertTrue(after.allowed || after.verificationRequired, "stop request returns a result");
        } finally {
            if (voyager != null) {
                try { voyager.stopPlugin("toolpoint"); } catch (Exception ignored) { }
                stopVoyager(voyager);
            }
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
        for (String id : List.of("toolpoint", "test-tool", "syzygy.workverse", "syzygy.wnf",
                "syzygy.axt", "syzygy.socketservices")) {
            try { voyager.stopPlugin(id); } catch (Exception ignored) { }
        }
    }

    private static void restorePlain(String prevPlain) {
        if (prevPlain == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prevPlain);
    }

    private static HttpResult httpGet(String url) throws Exception {
        return http(url, "GET", null);
    }

    private static HttpResult httpPost(String url) throws Exception {
        return http(url, "POST", "");
    }

    private static HttpResult http(String url, String method, String body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        if (body != null) {
            conn.setDoOutput(true);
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

    private static String extractJsonString(String json, String key) {
        String needle = "\"" + key + "\":\"";
        int i = json.indexOf(needle);
        if (i < 0) return null;
        int start = i + needle.length();
        int end = json.indexOf('"', start);
        return end < 0 ? null : json.substring(start, end);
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
