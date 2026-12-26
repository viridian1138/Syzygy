/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.wnf;

import java.util.List;
import java.util.Objects;

import org.syzygy.core.wnf.Bounds;
import org.syzygy.core.wnf.Edge;
import org.syzygy.core.wnf.Node;
import org.syzygy.core.wnf.NodeGraph;
import org.syzygy.core.wnf.WnfService;

public final class WnfServiceImpl implements WnfService {

    @Override
    public NodeGraph createGraph() {
        return new NodeGraph();
    }

    @Override
    public Node findById(NodeGraph graph, String id) {
        return require(graph).findById(id);
    }

    @Override
    public List<Node> allNodes(NodeGraph graph) {
        return require(graph).allNodes();
    }

    @Override
    public List<Edge> allEdges(NodeGraph graph) {
        return require(graph).allEdges();
    }

    @Override
    public List<Node> childrenOf(NodeGraph graph, String nodeId) {
        return require(graph).childrenOf(nodeId);
    }

    @Override
    public List<Node> parentsOf(NodeGraph graph, String nodeId) {
        return require(graph).parentsOf(nodeId);
    }

    @Override
    public Bounds bounds(NodeGraph graph) {
        return require(graph).bounds();
    }

    @Override
    public NodeGraph snapshot(NodeGraph graph) {
        return require(graph).snapshot();
    }

    private static NodeGraph require(NodeGraph graph) {
        return Objects.requireNonNull(graph, "graph");
    }
}
