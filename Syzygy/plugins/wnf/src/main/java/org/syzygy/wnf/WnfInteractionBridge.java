/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.event.AxtEvent;
import org.syzygy.core.wnf.DragController;
import org.syzygy.core.wnf.MoveConstraint;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.Ray;
import org.syzygy.core.wnf.Selection;
import org.syzygy.core.wnf.Vec3;

public final class WnfInteractionBridge {

    public static final String TYPE_SELECT = "wnf-select";
    public static final String TYPE_DESELECT = "wnf-deselect";
    public static final String TYPE_DRAG_BEGIN = "wnf-drag-begin";
    public static final String TYPE_DRAG_UPDATE = "wnf-drag-update";
    public static final String TYPE_DRAG_END = "wnf-drag-end";

    private static final WnfInteractionBridge GLOBAL = new WnfInteractionBridge(new NodeGraph());

    private final NodeGraph graph;
    private final Selection selection = new Selection();
    private final DragController drag;
    private final WnfAxtRenderer renderer;
    private String designatedNodeId;

    public WnfInteractionBridge(NodeGraph graph) {
        this(graph, WnfAxtRenderer.EVENT_PATH);
    }

    public WnfInteractionBridge(NodeGraph graph, String eventPath) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.drag = new DragController(graph);
        this.renderer = new WnfAxtRenderer(graph, selection, eventPath);
    }

    public static WnfInteractionBridge global() { return GLOBAL; }

    public NodeGraph graph() { return graph; }
    public Selection selection() { return selection; }
    public DragController dragController() { return drag; }
    public String designatedNodeId() { return designatedNodeId; }

    public String render() { return renderer.render(); }

    public String handleJson(String json) {
        return handle(AxtEvent.parse(json));
    }

    public String handle(AxtEvent event) {
        Objects.requireNonNull(event, "event");
        Map<String, Object> payload = event.payload();
        switch (event.type()) {
            case TYPE_SELECT:
            case AxtEvent.TYPE_DESIGNATE: {
                String nodeId = resolveNodeId(event, payload);
                if (nodeId != null) {
                    designatedNodeId = nodeId;
                    if (Boolean.TRUE.equals(payload.get("additive"))) {
                        selection.add(nodeId);
                    } else {
                        selection.select(nodeId);
                    }
                }
                break;
            }
            case TYPE_DESELECT:
            case AxtEvent.TYPE_UNDESIGNATE: {
                String nodeId = resolveNodeId(event, payload);
                if (nodeId != null) {
                    selection.remove(nodeId);
                    if (nodeId.equals(designatedNodeId)) designatedNodeId = null;
                }
                break;
            }
            case TYPE_DRAG_BEGIN:
            case AxtEvent.TYPE_TRIGGER_DOWN: {
                String nodeId = resolveNodeId(event, payload);
                if (nodeId != null && graph.node(nodeId) != null) {
                    designatedNodeId = nodeId;
                    if (!Boolean.TRUE.equals(payload.get("additive"))) {
                        selection.select(nodeId);
                    } else {
                        selection.add(nodeId);
                    }
                    applyDragOptions(payload);
                    drag.begin(nodeId, rayFrom(payload, nodeId));
                }
                break;
            }
            case TYPE_DRAG_UPDATE:
            case AxtEvent.TYPE_CONTROLLER_MOVE: {
                if (drag.isActive()) {
                    String nodeId = drag.activeNode().id();
                    drag.update(rayFrom(payload, nodeId));
                } else {
                    String nodeId = resolveNodeId(event, payload);
                    if (nodeId != null && graph.node(nodeId) != null) {
                        designatedNodeId = nodeId;
                        selection.select(nodeId);
                    }
                }
                break;
            }
            case TYPE_DRAG_END:
            case AxtEvent.TYPE_TRIGGER_UP: {
                drag.end();
                break;
            }
            default:
                break;
        }
        return render();
    }

    private String resolveNodeId(AxtEvent event, Map<String, Object> payload) {
        Object raw = payload.get("nodeId");
        if (raw != null && !String.valueOf(raw).isEmpty()) {
            return String.valueOf(raw);
        }
        String target = event.target();
        if (target == null || target.isEmpty()) return designatedNodeId;
        for (Node node : graph.allNodes()) {
            if (WnfAxtRenderer.nodeWidgetId(node.id()).equals(target)) {
                return node.id();
            }
        }
        return target.startsWith("wnf_node_") ? null : target;
    }

    private Ray rayFrom(Map<String, Object> payload, String nodeId) {
        Vec3 origin = vec3(payload.get("rayOrigin"));
        Vec3 direction = vec3(payload.get("rayDirection"));
        if (origin == null) {
            Node node = graph.node(nodeId);
            Vec3 pos = node == null ? Vec3.ZERO : node.position();
            origin = new Vec3(pos.x(), pos.y() + 5.0, pos.z());
        }
        if (direction == null) {
            direction = new Vec3(0, -1, 0);
        }
        return new Ray(origin, direction);
    }

    @SuppressWarnings("unchecked")
    private static Vec3 vec3(Object value) {
        if (value instanceof List) {
            List<Object> list = (List<Object>) value;
            if (list.size() < 3) return null;
            return new Vec3(num(list.get(0)), num(list.get(1)), num(list.get(2)));
        }
        if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            if (!map.containsKey("x") || !map.containsKey("y") || !map.containsKey("z")) return null;
            return new Vec3(num(map.get("x")), num(map.get("y")), num(map.get("z")));
        }
        return null;
    }

    private static double num(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        return Double.parseDouble(String.valueOf(value));
    }

    @SuppressWarnings("unchecked")
    private void applyDragOptions(Map<String, Object> payload) {
        Object grid = payload.get("gridSize");
        if (grid instanceof Number) drag.setGridSize(((Number) grid).doubleValue());
        Object constraint = payload.get("constraint");
        if (!(constraint instanceof Map)) return;
        Map<String, Object> c = (Map<String, Object>) constraint;
        String mode = c.get("mode") == null ? "FREE" : String.valueOf(c.get("mode")).toUpperCase();
        Vec3 axis = vec3(c.get("axis"));
        if ("AXIS".equals(mode) && axis != null) drag.setConstraint(MoveConstraint.axis(axis));
        else if ("PLANE".equals(mode) && axis != null) drag.setConstraint(MoveConstraint.plane(axis));
        else drag.setConstraint(MoveConstraint.free());
    }
}
