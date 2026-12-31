/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.syzygy.axt.controller.AxtControllerInteraction;
import org.syzygy.axt.controller.AxtControllerUpdateContributor;
import org.syzygy.axt.event.AxtEvent;
import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.AxtButtonState;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.socketservices.ContentContributorRegistry;
import org.syzygy.socketservices.SocketServicesHttpService;

public final class AxtWebXrSceneTest {
    private AxtWebXrSceneTest() {}

    public static void testRoomSnapshotsWallsAndDeskOptional() {
        AxtRoomBuilder builder = new AxtRoomBuilder();
        String full = builder.build(new RoomConfig(true, true));
        String bare = builder.build(new RoomConfig(false, false));

        assertTrue(full.contains(AxtRoomBuilder.MARKER_FLOOR), full);
        assertTrue(full.contains(AxtRoomBuilder.MARKER_WALLS), full);
        assertTrue(full.contains(AxtRoomBuilder.MARKER_DESK), full);
        assertTrue(full.contains(AxtRoomBuilder.MARKER_ANIMATION), full);
        assertTrue(full.contains("userData.kind = \"room-wall\""), full);
        assertTrue(full.contains("userData.kind = \"room-desk\""), full);

        assertTrue(bare.contains(AxtRoomBuilder.MARKER_FLOOR), bare);
        assertTrue(bare.contains(AxtRoomBuilder.MARKER_ANIMATION), bare);
        assertFalse(bare.contains(AxtRoomBuilder.MARKER_WALLS), bare);
        assertFalse(bare.contains(AxtRoomBuilder.MARKER_DESK), bare);
        assertFalse(bare.contains("userData.kind = \"room-wall\""), bare);
        assertFalse(bare.contains("userData.kind = \"room-desk\""), bare);

        assertEquals(full, builder.build(new RoomConfig(true, true)));
        assertEquals(bare, builder.build(new RoomConfig(false, false)));
        assertTrue(full.contains("const animatedCube = new THREE.Group();"), full);
        assertTrue(full.contains("tmpObj.artScene.animatedCube = animatedCube;"), full);
        assertTrue(full.contains("tmpObj.artScene.actionButton = actionButton;"), full);
        assertTrue(full.contains("tmpObj.artScene.selectableText = selectableText;"), full);
        assertTrue(full.contains("const controller0 = new THREE.Group();"), full);
        assertTrue(full.contains("const pickRay0 = new THREE.Group();"), full);
        assertTrue(full.contains("userData.kind = \"axt-controller\""), full);
        assertTrue(full.contains("userData.kind = \"axt-pick-ray\""), full);
        assertTrue(full.contains("tmpObj.artScene.controller0 = controller0;"), full);
        assertTrue(full.contains("tmpObj.artScene.pickRay0 = pickRay0;"), full);
        assertEquals("tmpObj.artScene.animatedCube", AxtRoomBuilder.ANIMATED_WIDGET_TARGET);
    }

    public static void testWidgetIncrementalUpdateApisEmitJs() {
        AxtButton button = new AxtButton("OK");
        button.setElementId("testButton");
        GraphicsContext gc = new GraphicsContext(new JsContext(), "scene", "artScene");
        button.setPosition(new Vector3(1, 2, 3), gc);
        button.setRotation(new Vector3(0, 0.5, 0), gc);
        button.setScale(new Vector3(2, 2, 2), gc);
        button.setVisible(false, gc);
        button.setState(AxtButtonState.PRESS, gc);
        String js = gc.script();
        assertTrue(js.contains("tmpObj.artScene.testButton.position.set(1, 2, 3);"), js);
        assertTrue(js.contains("tmpObj.artScene.testButton.rotation.set(0, 0.5, 0);"), js);
        assertTrue(js.contains("tmpObj.artScene.testButton.scale.set(2, 2, 2);"), js);
        assertTrue(js.contains("tmpObj.artScene.testButton.visible = false;"), js);
        assertTrue(js.contains("tmpObj.artScene.testButton.userData.setState(\"press\");"), js);
    }

    public static void testStructuredSceneApisEmitWithoutRawJs() {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("roomId", "room.java");
        attributes.put("is2D", true);
        attributes.put("scale", 1.5);
        attributes.put("tags", List.of("floor", "a\"b"));

        AxtScene contributed = new AxtScene("artScene");
        contributed.comment("plugin:marker")
                .sceneString("roomName", "Java \"Room\"")
                .sceneObject("javaRoomFloor", "workverse-room-floor", attributes)
                .sceneBoolean("initialized", true)
                .sceneNumber("version", 2)
                .sceneArray("tools", List.of("navigator", "console"));

        GraphicsContext gc = new GraphicsContext(new JsContext(), "scene", "artScene");
        contributed.emitInto(gc);
        String js = gc.script();
        assertTrue(js.contains("  // plugin:marker\n"), "comment");
        assertTrue(js.contains("scene.userData.roomName = \"Java \\\"Room\\\"\";"), "roomName");
        assertTrue(js.contains("scene.userData.javaRoomFloor = {\"kind\":\"workverse-room-floor\","
                + "\"roomId\":\"room.java\",\"is2D\":true,\"scale\":1.5,"
                + "\"tags\":[\"floor\",\"a\\\"b\"]};"), "javaRoomFloor");
        assertTrue(js.contains("scene.userData.initialized = true;"), "initialized");
        assertTrue(js.contains("scene.userData.version = 2;"), "version");
        assertTrue(js.contains("scene.userData.tools = [\"navigator\",\"console\"];"), "tools");

        GraphicsContext custom = new GraphicsContext(new JsContext(), "myScene", "customCtx");
        contributed.emitInto(custom);
        assertTrue(custom.script().contains("myScene.userData.roomName = \"Java \\\"Room\\\"\";"),
                custom.script());
        custom.sceneObject("entry", "item", Map.of("id", 1));
        custom.objectString("myObj", "label", "Desk");
        custom.objectNumber("myObj", "height", 0.75);
        custom.objectObject("myObj", "meta", Map.of("kind", "desk"));
        String customJs = custom.script();
        assertTrue(customJs.contains("myScene.userData.entry = {\"kind\":\"item\",\"id\":1};"), customJs);
        assertTrue(customJs.contains("myObj.userData.label = \"Desk\";"), customJs);
        assertTrue(customJs.contains("myObj.userData.height = 0.75;"), customJs);
        assertTrue(customJs.contains("myObj.userData.meta = {\"kind\":\"desk\"};"), customJs);
    }

    public static void testRuntimeBootstrapStaticAssertions() {
        String runtime = new AxtServiceImpl().getRuntimeScript();
        String[] markers = {
                "requestSession", "renderer.xr", "setAnimationLoop",
                "WebXR not available", "immersive-vr", "isSessionSupported",
                "renderer.xr.setSession(session)", "renderer.xr.enabled = true",
                "setReferenceSpaceType(\"local-floor\")", "THREE.Raycaster",
                "addEventListener(\"resize\"", "inline preview",
                "startImmersiveVr", "wireControllers", "createRenderer",
                "controller-move", "trigger-down", "trigger-up",
                "controller-connect", "controller-disconnect",
                "userData.elementId", "controllerRig.poll(frame)"
        };
        for (String marker : markers) {
            assertTrue(runtime.contains(marker), "missing runtime marker: " + marker);
        }
    }

    public static void testServerGeneratedAnimationDynamicUpdates() {
        double[] p0 = AxtSceneAnimator.pose(0);
        double[] p15 = AxtSceneAnimator.pose(15);
        assertDouble(1.5, p0[0]);
        assertDouble(1.4, p0[1]);
        assertDouble(-2.5, p0[2]);
        assertDouble(0.0, p0[3]);
        assertTrue(Math.abs(p15[0] - p0[0]) > 0.01, "frame 15 should move orb in x");

        String js0 = AxtSceneAnimator.frameJs(0);
        String js15 = AxtSceneAnimator.frameJs(15);
        assertTrue(js0.contains(AxtRoomBuilder.ANIMATED_WIDGET_TARGET + ".position.set(1.5, 1.4, -2.5);"), js0);
        assertTrue(js0.contains(AxtRoomBuilder.ANIMATED_WIDGET_TARGET + ".rotation.set(0, 0, 0);"), js0);
        assertTrue(js0.contains(AxtRoomBuilder.ANIMATED_WIDGET_TARGET + ".scale.set(1, 1, 1);"), js0);
        assertTrue(!js0.contains("userData.setState"), "animation must not override controller-driven button states");
        assertTrue(!js0.contains("selectableText.scale.set"), "animation must not override controller-driven label selection");
        assertTrue(js0.contains("scene.userData.animationFrame = 0;"), js0);
        assertTrue(js15.contains("scene.userData.animationFrame = 15;"), js15);
        assertFalse(js0.equals(js15), "different frames must emit different JS");
        assertEquals(js0, AxtSceneAnimator.frameJs(AxtSceneAnimator.LOOP_FRAMES));
        assertEquals(js15, AxtSceneAnimator.frameJs(15));

        String seq = AxtSceneAnimator.sequence(0, 3);
        assertTrue(seq.contains("animation-frame 0"), seq);
        assertTrue(seq.contains("animation-frame 1"), seq);
        assertTrue(seq.contains("animation-frame 2"), seq);
        assertFalse(seq.contains("animation-frame 3"), seq);
    }

    public static void testHtmlPageForChromiumXr() {
        String html = AxtPageContributor.getPageHtml();
        String[] markers = {
                "/axt/controller-update", "AXT.applyUpdateScript(script, ctx)",
                "<!DOCTYPE html>", "<meta name=\"viewport\"", "type=\"module\"",
                "import { AXT } from \"/axt/axt-runtime.js\";",
                "import { createScene } from \"/axt/scene\";",
                "id=\"axt-canvas\"", "id=\"axt-enter-vr\"", "AXT.boot(createScene",
                "/axt/animation?frame=", "AXT.applyUpdateScript(script, ctx)",
                "Enter VR", "WebXR"
        };
        for (String marker : markers) {
            assertTrue(html.contains(marker), "missing page marker: " + marker);
        }
        assertFalse(html.contains("http://"), "page must not use insecure http:// URLs");
        assertFalse(html.contains("https://unpkg.com"), "page must not depend on external CDNs");
    }

    public static void testHttpsEndpointsAndCertificateSanForChromiumXr() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        UsageRegistry usages = new FixedUsages(List.of(
                AxtRuntimeContributor.class, ThreeModuleContributor.class,
                AxtSceneContributor.class, AxtAnimationContributor.class,
                AxtPageContributor.class, AxtControllerUpdateContributor.class));
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.setContentRegistry(new ContentContributorRegistry(usages));
            svc.start(0);
            String base = svc.getBaseUrl();
            assertTrue(base.startsWith("https://127.0.0.1:"), base);

            HttpResult page = httpsGet(base + "axt/index.html");
            assertEquals(200, page.status);
            assertTrue(page.contentType.contains("text/html"), page.contentType);
            assertTrue(page.body.contains("Syzygy ArtScene"), page.body);

            HttpResult scene = httpsGet(base + "axt/scene");
            assertEquals(200, scene.status);
            assertTrue(scene.body.contains(AxtRoomBuilder.MARKER_WALLS), scene.body);
            assertTrue(scene.body.contains(AxtRoomBuilder.MARKER_DESK), scene.body);
            assertEquals(200, httpsGet(base + "axt/").status);

            HttpResult frame = httpsGet(base + "axt/animation?frame=15");
            assertEquals(200, frame.status);
            assertTrue(frame.body.contains("scene.userData.animationFrame = 15;"), frame.body);
            assertTrue(frame.body.contains(AxtRoomBuilder.ANIMATED_WIDGET_TARGET), frame.body);
            assertTrue(httpsGet(base + "axt/scene?frame=15").body.contains("animation-frame 15"));

            AxtControllerInteraction.global().clear();
            AxtControllerInteraction.global().handle(AxtEvent.parse(
                    "{\"type\":\"controller-move\",\"target\":\"controller-0\",\"payload\":{"
                            + "\"hand\":\"left\",\"index\":0,\"position\":[0.1,1.2,-0.3],"
                            + "\"rotation\":[0,0.5,0],\"designated\":\"selectableText\"}}"));
            HttpResult controllerUpdate = httpsGet(base + "axt/controller-update");
            assertEquals(200, controllerUpdate.status);
            assertTrue(controllerUpdate.contentType.contains("javascript"), controllerUpdate.contentType);
            assertTrue(controllerUpdate.body.contains("tmpObj.artScene.pickRay0.position.set(0.1, 1.2, -0.3);"),
                    controllerUpdate.body);
            assertTrue(controllerUpdate.body.contains("tmpObj.artScene.selectableText.scale.set(2, 2, 2);"),
                    controllerUpdate.body);

            HttpResult runtime = httpsGet(base + "axt/axt-runtime.js");
            assertEquals(200, runtime.status);
            assertTrue(runtime.body.contains("requestSession"), runtime.body);
            assertEquals(200, httpsGet(base + "axt/three.module.js").status);
        } finally {
            AxtControllerInteraction.global().clear();
            svc.stop();
            if (prev == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }

        KeyStore ks = loadKeystore();
        X509Certificate cert = (X509Certificate) ks.getCertificate("syzygy");
        assertNotNull(cert, "missing certificate for alias syzygy");
        Collection<List<?>> san = cert.getSubjectAlternativeNames();
        assertNotNull(san, "certificate must have SubjectAlternativeNames for ChromiumXR");
        boolean dnsLocalhost = false;
        boolean ipLoopback = false;
        for (List<?> entry : san) {
            Integer type = (Integer) entry.get(0);
            Object value = entry.get(1);
            if (type == 2 && "localhost".equals(value)) dnsLocalhost = true;
            if (type == 7 && "127.0.0.1".equals(value)) ipLoopback = true;
        }
        assertTrue(dnsLocalhost, "certificate SAN missing dns:localhost");
        assertTrue(ipLoopback, "certificate SAN missing ip:127.0.0.1");
    }

    private static KeyStore loadKeystore() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = SocketServicesHttpService.class.getResourceAsStream("/syzygy-keystore.p12")) {
            assertNotNull(in, "missing keystore resource");
            ks.load(in, "syzygy".toCharArray());
        }
        return ks;
    }

    private static HttpResult httpsGet(String url) throws Exception {
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(null, new TrustManager[] { new X509TrustManager() {
            public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[0]; }
            public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) { }
            public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) { }
        } }, new java.security.SecureRandom());
        HostnameVerifier hv = (hostname, session) -> true;
        HttpsURLConnection conn = (HttpsURLConnection) URI.create(url).toURL().openConnection();
        conn.setSSLSocketFactory(ssl.getSocketFactory());
        conn.setHostnameVerifier(hv);
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        int status = conn.getResponseCode();
        InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String body = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        String contentType = conn.getHeaderField("Content-Type");
        conn.disconnect();
        return new HttpResult(status, contentType, body);
    }

    private static void assertDouble(double expected, double actual) {
        assertTrue(Math.abs(expected - actual) < 0.000001, "expected " + expected + " but was " + actual);
    }

    private static final class HttpResult {
        final int status;
        final String contentType;
        final String body;
        HttpResult(int status, String contentType, String body) {
            this.status = status; this.contentType = contentType; this.body = body;
        }
    }

    private static final class FixedUsages implements UsageRegistry {
        private final List<Usage> usages = new ArrayList<>();
        FixedUsages(List<Class<?>> classes) {
            int i = 1;
            for (Class<?> cls : classes) {
                usages.add(new Usage("axt#" + i++, ContentContributorRegistry.USAGE_POINT_ID,
                        cls.getName(), Map.of(), "syzygy.axt"));
            }
        }
        @Override public Set<String> getUsagePointIds() { return Set.of(ContentContributorRegistry.USAGE_POINT_ID); }
        @Override public List<Usage> getUsages(String usagePointId) { return new ArrayList<>(usages); }
        @Override public Object instantiate(Usage usage) throws Exception {
            Class<?> cls = Class.forName(usage.className(), true, AxtWebXrSceneTest.class.getClassLoader());
            return cls.getDeclaredConstructor().newInstance();
        }
        @Override public void addUsageListener(String usagePointId, UsageListener listener) { }
        @Override public void removeUsageListener(String usagePointId, UsageListener listener) { }
    }
}
