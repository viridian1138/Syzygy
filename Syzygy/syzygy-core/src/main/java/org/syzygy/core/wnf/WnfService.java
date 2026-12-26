/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.wnf;

import java.util.List;

/**
 * Service interface for WNF graph creation and query helpers.
 */
public interface WnfService {

    NodeGraph createGraph();

    Node findById(NodeGraph graph, String id);

    List<Node> allNodes(NodeGraph graph);

    List<Edge> allEdges(NodeGraph graph);

    List<Node> childrenOf(NodeGraph graph, String nodeId);

    List<Node> parentsOf(NodeGraph graph, String nodeId);

    Bounds bounds(NodeGraph graph);

    NodeGraph snapshot(NodeGraph graph);
}
