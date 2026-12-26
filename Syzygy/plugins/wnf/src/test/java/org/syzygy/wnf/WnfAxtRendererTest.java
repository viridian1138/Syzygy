/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.core.wnf.Edge;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.Vec3;

public final class WnfAxtRendererTest {
    private WnfAxtRendererTest() {}

    public static void testRenderThreeNodeTwoEdgeSnapshot() {
        NodeGraph graph = sampleGraph();
        WnfAxtRenderer renderer = new WnfAxtRenderer(graph);
        String js = renderer.render();

        assertEquals(js, renderer.render(), "deterministic render");
        assertTrue(count(js, ".userData.kind = \"axt-box\";") == 2, "2 box widgets: " + js);
        assertTrue(count(js, ".userData.kind = \"axt-sphere\";") == 1, "1 sphere widget");
        assertTrue(count(js, ".userData.kind = \"axt-edge\";") == 2, "2 edge widgets");
        assertTrue(js.contains(WnfAxtRenderer.nodeWidgetId("a") + ".position.set(0, 1, 0);"), "node a at (0,1,0)");
        assertTrue(js.contains(WnfAxtRenderer.nodeWidgetId("b") + ".position.set(2, 1, 0);"), "node b at (2,1,0)");
        assertTrue(js.contains(WnfAxtRenderer.nodeWidgetId("c") + ".position.set(4, 2, 0);"), "node c at (4,2,0)");
        assertTrue(js.contains("new THREE.Vector3(0, 1, 0)"), "edge start at (0,1,0)");
        assertTrue(js.contains("new THREE.Vector3(2, 1, 0)"), "edge end at (2,1,0)");
    }

    public static void testSelectEventUpdatesWnfSelection() {
        WnfInteractionBridge bridge = new WnfInteractionBridge(sampleGraph());
        WnfEventContributor contributor = new WnfEventContributor(bridge);
        String body = "{\"type\":\"wnf-select\",\"target\":\"" + WnfAxtRenderer.nodeWidgetId("b")
                + "\",\"payload\":{}}";
        byte[] response = contributor.handle(request("POST", body));
        String json = new String(response, StandardCharsets.UTF_8);

        assertEquals("application/json; charset=utf-8", contributor.contentType());
        assertTrue(json.contains("\"ok\":true"), json);
        assertEquals(List.of("b"), bridge.selection().selectedIds());
        assertTrue(bridge.render().contains(WnfAxtRenderer.nodeWidgetId("b") + ".userData.setSelected"),
                "selection highlight emitted");
    }

    public static void testDragEventChangesNodePositionByExpectedDelta() {
        WnfInteractionBridge bridge = new WnfInteractionBridge(sampleGraph());
        WnfEventContributor events = new WnfEventContributor(bridge);
        WnfSceneContributor scenes = new WnfSceneContributor(bridge);

        assertEquals("/wnf/event", events.pathPrefix());
        assertEquals("/wnf/scene", scenes.pathPrefix());
        assertEquals("text/javascript; charset=utf-8", scenes.contentType());
        String initial = new String(scenes.handle(request("GET", "")), StandardCharsets.UTF_8);
        assertEquals(bridge.render(), initial);

        String begin = "{\"type\":\"wnf-drag-begin\",\"target\":\"" + WnfAxtRenderer.nodeWidgetId("b")
                + "\",\"payload\":{\"nodeId\":\"b\",\"rayOrigin\":[2,5,0],\"rayDirection\":[0,-1,0]}}";
        String update = "{\"type\":\"wnf-drag-update\",\"target\":\"\",\"payload\":{\"rayOrigin\":[5,5,-3],\"rayDirection\":[0,-1,0]}}";
        String end = "{\"type\":\"wnf-drag-end\",\"target\":\"\",\"payload\":{}}";

        String r1 = new String(events.handle(request("POST", begin)), StandardCharsets.UTF_8);
        String r2 = new String(events.handle(request("POST", update)), StandardCharsets.UTF_8);
        String r3 = new String(events.handle(request("POST", end)), StandardCharsets.UTF_8);
        assertTrue(r1.contains("\"ok\":true"), r1);
        assertTrue(r2.contains("\"ok\":true"), r2);
        assertTrue(r3.contains("\"ok\":true"), r3);

        assertEquals(new Vec3(5, 1, -3), bridge.graph().findById("b").position());
        assertEquals(List.of("b"), bridge.selection().selectedIds());
        assertEquals(1, bridge.dragController().events().size());
        String updated = new String(scenes.handle(request("GET", "")), StandardCharsets.UTF_8);
        assertTrue(updated.contains(WnfAxtRenderer.nodeWidgetId("b") + ".position.set(5, 1, -3);"), "updated node position");
        assertTrue(updated.contains("new THREE.Line") || updated.contains("new THREE.Vector3(5, 1, -3)"),
                "edge endpoints updated");
    }

    private static NodeGraph sampleGraph() {
        NodeGraph graph = new NodeGraph();
        Node a = Node.of("a", "Alpha", "box", new Vec3(0, 1, 0)); a.setHalfExtents(new Vec3(0.5, 0.5, 0.5));
        Node b = Node.of("b", "Beta", "box", new Vec3(2, 1, 0)); b.setHalfExtents(new Vec3(0.5, 0.5, 0.5));
        Node c = Node.of("c", "Gamma", "sphere", new Vec3(4, 2, 0)); c.setHalfExtents(new Vec3(0.3, 0.3, 0.3));
        graph.addNode(a);
        graph.addNode(b);
        graph.addNode(c);
        graph.addEdge(new Edge("a", "b", "inherits"));
        graph.addEdge(new Edge("b", "c", "inherits"));
        return graph;
    }

    private static HttpRequestInfo request(String method, String body) {
        return new HttpRequestInfo(method, "/wnf/", "", null, body.getBytes(StandardCharsets.UTF_8));
    }

    private static int count(String text, String needle) {
        int total = 0;
        int idx = 0;
        while ((idx = text.indexOf(needle, idx)) >= 0) {
            total++;
            idx += needle.length();
        }
        return total;
    }
}
