/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.AxtScene;
import org.syzygy.axt.GraphicsContext;
import org.syzygy.axt.JsContext;
import org.syzygy.axt.Vector3;
import org.syzygy.axt.widget.AxtBox;
import org.syzygy.axt.widget.AxtEdge;
import org.syzygy.axt.widget.AxtSphere;
import org.syzygy.core.wnf.Edge;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.Selection;

public final class WnfAxtRenderer {

    public static final String APP_CONTEXT = "wnf";
    public static final String EVENT_PATH = "/wnf/event";
    public static final String SCENE_PATH = "/wnf/scene";

    private final NodeGraph graph;
    private final Selection selection;
    private final String eventPath;

    public WnfAxtRenderer(NodeGraph graph) {
        this(graph, new Selection(), EVENT_PATH);
    }

    public WnfAxtRenderer(NodeGraph graph, Selection selection, String eventPath) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.selection = Objects.requireNonNull(selection, "selection");
        this.eventPath = eventPath == null ? EVENT_PATH : eventPath;
    }

    public String render() {
        JsContext js = new JsContext();
        AxtScene scene = new AxtScene(APP_CONTEXT);
        GraphicsContext gc = scene.begin(js);

        Map<String, Vector3> positions = new LinkedHashMap<>();
        for (Node node : graph.allNodes()) {
            Vector3 pos = toAxt(node.position());
            positions.put(node.id(), pos);
            String id = nodeWidgetId(node.id());
            boolean selected = selection.isSelected(node.id());
            if ("sphere".equals(node.kind())) {
                AxtSphere sphere = new AxtSphere(node.label(), node.id());
                sphere.setRadius(0.3);
                sphere.setColor(selected ? "0xffaa33" : "0x44ccff");
                sphere.setEventPath(eventPath);
                sphere.setElementId(id);
                sphere.setPosition(pos);
                sphere.setRotation(toAxt(node.rotation()));
                sphere.setScale(toAxt(node.scale()));
                sphere.emitInto(gc);
                sphere.addToScene(gc);
            } else {
                AxtBox box = new AxtBox(node.label(), node.id());
                box.setSize(0.5, 0.5, 0.5);
                box.setColor(selected ? "0xffaa33" : "0x66aadd");
                box.setEventPath(eventPath);
                box.setElementId(id);
                box.setPosition(pos);
                box.setRotation(toAxt(node.rotation()));
                box.setScale(toAxt(node.scale()));
                box.emitInto(gc);
                box.addToScene(gc);
            }
        }

        for (Edge edge : graph.allEdges()) {
            Vector3 start = positions.get(edge.sourceId());
            Vector3 end = positions.get(edge.targetId());
            if (start == null || end == null) continue;
            AxtEdge line = new AxtEdge(start, end);
            line.setColor("0xffcc44");
            line.setSourceId(edge.sourceId());
            line.setTargetId(edge.targetId());
            line.setElementId(edgeWidgetId(edge));
            line.emitInto(gc);
            line.addToScene(gc);
        }

        scene.end(js);
        return js.build();
    }

    public static String nodeWidgetId(String nodeId) {
        return "wnf_node_" + sanitize(nodeId) + "_" + Integer.toHexString(Objects.requireNonNull(nodeId, "nodeId").hashCode());
    }

    public static String edgeWidgetId(Edge edge) {
        Objects.requireNonNull(edge, "edge");
        String key = edge.sourceId() + "|" + edge.targetId() + "|" + edge.kind();
        return "wnf_edge_" + sanitize(edge.sourceId()) + "_" + sanitize(edge.targetId()) + "_"
                + sanitize(edge.kind()) + "_" + Integer.toHexString(key.hashCode());
    }

    private static String sanitize(String text) {
        String cleaned = text.replaceAll("[^A-Za-z0-9_]", "_");
        return cleaned.isEmpty() ? "_" : cleaned;
    }

    private static Vector3 toAxt(org.syzygy.core.wnf.Vec3 v) {
        return new Vector3(v.x(), v.y(), v.z());
    }
}
