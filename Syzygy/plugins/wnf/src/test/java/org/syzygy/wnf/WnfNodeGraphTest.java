/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertTrue;

import java.util.List;

import org.syzygy.core.wnf.Bounds;
import org.syzygy.core.wnf.Edge;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.Vec3;
import org.syzygy.core.wnf.WnfService;

public final class WnfNodeGraphTest {
    private WnfNodeGraphTest() {}

    public static void testSmallInheritanceGraphQueries() {
        WnfService svc = new WnfServiceImpl();
        NodeGraph graph = svc.createGraph();
        graph.addNode(Node.of("base", "Base", "class", new Vec3(0, 0, 0)));
        graph.addNode(Node.of("mid", "Mid", "class", new Vec3(2, 1, 0)));
        graph.addNode(Node.of("leaf", "Leaf", "class", new Vec3(-1, 3, 2)));
        graph.addEdge(new Edge("base", "mid", "inherits"));
        graph.addEdge(new Edge("mid", "leaf", "inherits"));

        assertEquals(List.of("mid"), ids(svc.childrenOf(graph, "base")));
        assertEquals(List.of("mid"), ids(svc.parentsOf(graph, "leaf")));
        assertEquals(List.of("base"), ids(svc.parentsOf(graph, "mid")));
        assertEquals(List.of("leaf"), ids(svc.childrenOf(graph, "mid")));
        assertTrue(svc.childrenOf(graph, "leaf").isEmpty(), "leaf should have no children");
        assertTrue(svc.parentsOf(graph, "base").isEmpty(), "base should have no parents");

        List<Edge> edges = svc.allEdges(graph);
        assertEquals(2, edges.size());
        assertEquals("base", edges.get(0).sourceId());
        assertEquals("mid", edges.get(0).targetId());
        assertEquals("mid", edges.get(1).sourceId());
        assertEquals("leaf", edges.get(1).targetId());
    }

    public static void testBoundsEncloseAllNodePositions() {
        NodeGraph graph = new NodeGraph();
        graph.addNode(Node.of("a", "A", "class", new Vec3(-2, 4, 1)));
        graph.addNode(Node.of("b", "B", "class", new Vec3(5, -1, 0)));
        graph.addNode(Node.of("c", "C", "class", new Vec3(1, 2, 9)));
        Bounds bounds = graph.bounds();
        assertNotNull(bounds, "bounds");
        assertEquals(new Vec3(-2, -1, 0), bounds.min());
        assertEquals(new Vec3(5, 4, 9), bounds.max());
    }

    public static void testOrderingIsStableAcrossRuns() {
        NodeGraph graph = sampleGraph();
        List<String> nodeIds = ids(graph.allNodes());
        List<String> edgeIds = edgeIds(graph.allEdges());
        assertEquals(List.of("a", "b", "c"), nodeIds);
        assertEquals(List.of("a->b:inherits", "a->c:uses", "b->c:inherits"), edgeIds);

        NodeGraph again = sampleGraph();
        assertEquals(nodeIds, ids(again.allNodes()));
        assertEquals(edgeIds, edgeIds(again.allEdges()));
    }

    public static void testQuerySnapshotsAreImmutableViews() {
        WnfService svc = new WnfServiceImpl();
        NodeGraph graph = sampleGraph();
        Node found = svc.findById(graph, "a");
        assertNotNull(found, "found");
        assertEquals("A", found.label());
        assertNull(svc.findById(graph, "missing"));

        found.setLabel("mutated-copy");
        assertEquals("A", svc.findById(graph, "a").label());
        assertEquals(3, svc.allNodes(graph).size());
        assertTrue(expectUnsupported(() -> svc.allNodes(graph).add(Node.of("x", "X", "k", Vec3.ZERO))));
    }

    private static NodeGraph sampleGraph() {
        NodeGraph graph = new NodeGraph();
        graph.addNode(Node.of("c", "C", "class", new Vec3(2, 0, 0)));
        graph.addNode(Node.of("a", "A", "class", new Vec3(0, 0, 0)));
        graph.addNode(Node.of("b", "B", "class", new Vec3(1, 0, 0)));
        graph.addEdge(new Edge("b", "c", "inherits"));
        graph.addEdge(new Edge("a", "c", "uses"));
        graph.addEdge(new Edge("a", "b", "inherits"));
        return graph;
    }

    private static List<String> ids(List<Node> nodes) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (Node node : nodes) out.add(node.id());
        return out;
    }

    private static List<String> edgeIds(List<Edge> edges) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (Edge edge : edges) out.add(edge.sourceId() + "->" + edge.targetId() + ":" + edge.kind());
        return out;
    }

    private static boolean expectUnsupported(Runnable action) {
        try {
            action.run();
            return false;
        } catch (UnsupportedOperationException e) {
            return true;
        }
    }
}
