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
import org.syzygy.core.wnf.DragController;
import org.syzygy.core.wnf.Edge;
import org.syzygy.core.wnf.HitTest;
import org.syzygy.core.wnf.MoveConstraint;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.Ray;
import org.syzygy.core.wnf.Selection;
import org.syzygy.core.wnf.Vec3;

public final class WnfInteractionTest {
    private WnfInteractionTest() {}

    public static void testRayFromAboveHitsNearestVerticallyStackedNode() {
        NodeGraph graph = new NodeGraph();
        Node top = Node.of("top", "Top", "box", new Vec3(0, 2, 0));
        top.setHalfExtents(new Vec3(0.5, 0.5, 0.5));
        Node bottom = Node.of("bottom", "Bottom", "box", new Vec3(0, 0, 0));
        bottom.setHalfExtents(new Vec3(0.5, 0.5, 0.5));
        graph.addNode(top);
        graph.addNode(bottom);

        Node hit = HitTest.nearest(new Ray(new Vec3(0, 5, 0), new Vec3(0, -1, 0)), graph);
        assertNotNull(hit, "hit");
        assertEquals("top", hit.id());
    }

    public static void testPlaneConstrainedDrag() {
        NodeGraph graph = graphWithNode("n1", new Vec3(0, 1, 0));
        DragController drag = new DragController(graph);
        drag.setConstraint(MoveConstraint.plane(new Vec3(0, 1, 0))); // XZ plane
        drag.begin("n1", new Ray(new Vec3(0, 5, 0), new Vec3(0, -1, 0)));
        Vec3 moved = drag.update(new Ray(new Vec3(3, 5, -2), new Vec3(0, -1, 0)));
        assertEquals(new Vec3(3, 1, -2), moved);
        assertEquals(new Vec3(3, 1, -2), graph.node("n1").position());
        drag.end();
    }

    public static void testAxisConstrainedDrag() {
        NodeGraph graph = graphWithNode("n1", new Vec3(1, 2, 3));
        DragController drag = new DragController(graph);
        drag.setConstraint(MoveConstraint.axis(new Vec3(1, 0, 0)));
        drag.begin("n1", new Ray(new Vec3(1, 5, 3), new Vec3(0, -1, 0)));
        Vec3 moved = drag.update(new Ray(new Vec3(7, 5, 9), new Vec3(0, -1, 0)));
        assertEquals(new Vec3(7, 2, 3), moved);
        assertEquals(new Vec3(7, 2, 3), graph.node("n1").position());
    }

    public static void testGridSnappingQuantizesPositions() {
        NodeGraph graph = graphWithNode("n1", new Vec3(0, 0, 0));
        DragController drag = new DragController(graph);
        drag.setGridSize(0.5);
        drag.begin("n1", new Ray(new Vec3(0, 5, 0), new Vec3(0, -1, 0)));
        Vec3 moved = drag.update(new Ray(new Vec3(1.2, 5, -0.26), new Vec3(0, -1, 0)));
        assertEquals(new Vec3(1.0, 0.0, -0.5), moved);
    }

    public static void testSelectionAndDragDoNotCorruptGraphQueries() {
        NodeGraph graph = new NodeGraph();
        Node a = Node.of("a", "A", "class", new Vec3(0, 0, 0)); a.setHalfExtents(new Vec3(0.5,0.5,0.5)); graph.addNode(a);
        Node b = Node.of("b", "B", "class", new Vec3(2, 0, 0)); b.setHalfExtents(new Vec3(0.5,0.5,0.5)); graph.addNode(b);
        Node c = Node.of("c", "C", "class", new Vec3(4, 0, 0)); c.setHalfExtents(new Vec3(0.5,0.5,0.5)); graph.addNode(c);
        graph.addEdge(new Edge("a", "b", "inherits"));
        graph.addEdge(new Edge("b", "c", "inherits"));

        Selection sel = new Selection();
        sel.select("b");
        assertTrue(sel.isSelected("b"));
        assertTrue(!sel.isSelected("a"));
        sel.toggle("a");
        assertEquals(List.of("a", "b"), sel.selectedIds());
        sel.toggle("b");
        assertEquals(List.of("a"), sel.selectedIds());
        sel.clear();
        assertTrue(sel.selectedIds().isEmpty());

        DragController drag = new DragController(graph);
        drag.setConstraint(MoveConstraint.axis(new Vec3(1, 0, 0)));
        drag.begin("b", new Ray(new Vec3(2, 5, 0), new Vec3(0, -1, 0)));
        drag.update(new Ray(new Vec3(5, 5, 0), new Vec3(0, -1, 0)));
        drag.end();

        assertEquals(new Vec3(5, 0, 0), graph.node("b").position());
        assertEquals(List.of("b"), ids(graph.childrenOf("a")));
        assertEquals(List.of("b"), ids(graph.parentsOf("c")));
        assertEquals(List.of("a", "b", "c"), ids(graph.allNodes()));
        assertEquals(2, graph.allEdges().size());
        assertTrue(drag.events().size() >= 1);
        assertEquals("b", drag.events().get(0).nodeId());
    }

    public static void testDragClampStaysWithinBounds() {
        NodeGraph graph = graphWithNode("n1", new Vec3(0, 0, 0)); // halfExtents 0.5
        DragController drag = new DragController(graph);
        drag.setClampBounds(new Bounds(new Vec3(-1, -1, -1), new Vec3(1, 1, 1)));
        drag.begin("n1", new Ray(new Vec3(0, 5, 0), new Vec3(0, -1, 0)));
        Vec3 moved = drag.update(new Ray(new Vec3(10, 5, 10), new Vec3(0, -1, 0)));
        assertEquals(new Vec3(0.5, 0, 0.5), moved);
    }

    private static NodeGraph graphWithNode(String id, Vec3 pos) {
        NodeGraph graph = new NodeGraph();
        Node n = Node.of(id, id, "box", pos);
        n.setHalfExtents(new Vec3(0.5, 0.5, 0.5));
        graph.addNode(n);
        return graph;
    }

    private static List<String> ids(List<Node> nodes) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (Node node : nodes) out.add(node.id());
        return out;
    }
}
