/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mutable WNF graph with deterministic, immutable snapshot query views.
 */
public final class NodeGraph {
    private static final Comparator<Node> NODE_ORDER = Comparator.comparing(Node::id);
    private static final Comparator<Edge> EDGE_ORDER = Comparator
            .comparing(Edge::sourceId)
            .thenComparing(Edge::targetId)
            .thenComparing(Edge::kind);

    private final LinkedHashMap<String, Node> nodes = new LinkedHashMap<>();
    private final ArrayList<Edge> edges = new ArrayList<>();

    public void addNode(Node node) {
        Objects.requireNonNull(node, "node");
        if (nodes.containsKey(node.id())) {
            throw new IllegalArgumentException("duplicate node id: " + node.id());
        }
        nodes.put(node.id(), node);
    }

    public void addEdge(Edge edge) {
        Objects.requireNonNull(edge, "edge");
        if (!nodes.containsKey(edge.sourceId())) {
            throw new IllegalArgumentException("unknown source node: " + edge.sourceId());
        }
        if (!nodes.containsKey(edge.targetId())) {
            throw new IllegalArgumentException("unknown target node: " + edge.targetId());
        }
        edges.add(edge);
    }

    /** Returns an immutable snapshot copy, or null if absent. */
    public Node findById(String id) {
        Node node = nodes.get(Objects.requireNonNull(id, "id"));
        return node == null ? null : node.copy();
    }

    /** Returns the mutable node for interaction/mutation, or null if absent. */
    public Node node(String id) {
        return nodes.get(Objects.requireNonNull(id, "id"));
    }

    public List<Node> allNodes() {
        ArrayList<Node> out = new ArrayList<>(nodes.size());
        for (Node node : nodes.values()) {
            out.add(node.copy());
        }
        Collections.sort(out, NODE_ORDER);
        return Collections.unmodifiableList(out);
    }

    public List<Edge> allEdges() {
        ArrayList<Edge> out = new ArrayList<>(edges);
        Collections.sort(out, EDGE_ORDER);
        return Collections.unmodifiableList(out);
    }

    public List<Node> childrenOf(String nodeId) {
        requireNode(nodeId);
        ArrayList<Node> out = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.sourceId().equals(nodeId)) {
                Node child = nodes.get(edge.targetId());
                if (child != null) out.add(child.copy());
            }
        }
        Collections.sort(out, NODE_ORDER);
        return Collections.unmodifiableList(out);
    }

    public List<Node> parentsOf(String nodeId) {
        requireNode(nodeId);
        ArrayList<Node> out = new ArrayList<>();
        for (Edge edge : edges) {
            if (edge.targetId().equals(nodeId)) {
                Node parent = nodes.get(edge.sourceId());
                if (parent != null) out.add(parent.copy());
            }
        }
        Collections.sort(out, NODE_ORDER);
        return Collections.unmodifiableList(out);
    }

    public Bounds bounds() {
        if (nodes.isEmpty()) {
            return null;
        }
        Bounds out = null;
        for (Node node : nodes.values()) {
            Bounds b = node.bounds();
            out = out == null ? b : out.union(b);
        }
        return out;
    }

    public NodeGraph snapshot() {
        NodeGraph copy = new NodeGraph();
        for (Node node : allNodes()) {
            copy.nodes.put(node.id(), node);
        }
        for (Edge edge : allEdges()) {
            copy.edges.add(edge);
        }
        return copy;
    }

    private void requireNode(String nodeId) {
        Objects.requireNonNull(nodeId, "nodeId");
        if (!nodes.containsKey(nodeId)) {
            throw new IllegalArgumentException("unknown node: " + nodeId);
        }
    }
}
