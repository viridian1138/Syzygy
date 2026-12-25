/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.syzygy.voyager;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.syzygy.core.plugin.Dependency;
import org.syzygy.core.plugin.PluginDescriptor;
import org.syzygy.core.plugin.VersionRange;

/**
 * Tests for Voyager dependency graph resolution.
 */
public final class DependencyGraphTest {

    private DependencyGraphTest() {
        // static test methods only
    }

    public static void testLinearChainOrder() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("A"));
        reg.add(plugin("B", dep("A")));
        reg.add(plugin("C", dep("B")));

        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        List<String> order = graph.startOrder();
        assertTrue(order.indexOf("A") < order.indexOf("B"), "A before B");
        assertTrue(order.indexOf("B") < order.indexOf("C"), "B before C");
        assertFalse(graph.cycleCheck().hasCycle());
        assertTrue(graph.missingDependencies().isEmpty());
    }

    public static void testDiamondOrderAndTransitiveDependents() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("A"));
        reg.add(plugin("B", dep("A")));
        reg.add(plugin("C", dep("A")));
        reg.add(plugin("D", dep("B"), dep("C")));

        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        List<String> order = graph.startOrder();
        assertTrue(order.indexOf("A") < order.indexOf("B"), "A before B");
        assertTrue(order.indexOf("A") < order.indexOf("C"), "A before C");
        assertTrue(order.indexOf("B") < order.indexOf("D"), "B before D");
        assertTrue(order.indexOf("C") < order.indexOf("D"), "C before D");
        assertEquals("D", order.get(order.size() - 1));
        assertEquals(List.of("A", "B", "C", "D"), order, "deterministic tie-break by id");

        assertEquals(Set.of("B", "C", "D"), graph.transitiveDependents("A"));
        assertEquals(Set.of("D"), graph.transitiveDependents("B"));
        assertEquals(Set.of("D"), graph.transitiveDependents("C"));
        assertEquals(Set.of(), graph.transitiveDependents("D"));

        assertEquals(Set.of("B", "C"), graph.directDependents("A"));
        assertEquals(Set.of("A"), graph.dependenciesOf("B"));
        assertEquals(Set.of("A", "B", "C"), graph.transitiveDependencies("D"));
    }

    public static void testCycleReported() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("A", dep("B")));
        reg.add(plugin("B", dep("A")));

        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        CycleResult cycle = graph.cycleCheck();
        assertTrue(cycle.hasCycle());
        assertTrue(cycle.path().contains("A"), cycle.path().toString());
        assertTrue(cycle.path().contains("B"), cycle.path().toString());
        // path should show a cycle (starts and ends at same node)
        List<String> path = cycle.path();
        assertEquals(path.get(0), path.get(path.size() - 1), "cycle path closes");

        assertThrows(VoyagerException.class, () -> graph.startOrder());
    }

    public static void testMissingDependencyReported() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("B", dep("A")));

        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        List<String> missing = graph.missingDependencies();
        assertEquals(1, missing.size());
        assertTrue(missing.get(0).contains("B"), missing.get(0));
        assertTrue(missing.get(0).contains("A"), missing.get(0));
        assertThrows(VoyagerException.class, () -> graph.startOrder());
    }

    public static void testVersionMismatchReported() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("A", "2.0.0"));
        reg.add(plugin("B", new Dependency("A", VersionRange.parse("[1.0.0,2.0.0)"))));

        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        List<String> mismatches = graph.dependencyVersionMismatches();
        assertEquals(1, mismatches.size());
        assertTrue(mismatches.get(0).contains("B"), mismatches.get(0));
        assertTrue(mismatches.get(0).contains("A"), mismatches.get(0));
        assertTrue(mismatches.get(0).contains("2.0.0"), mismatches.get(0));
        assertThrows(VoyagerException.class, () -> graph.startOrder());
    }

    public static void testUnknownPluginQueriesThrow() throws Exception {
        PluginRegistry reg = new PluginRegistry();
        reg.add(plugin("A"));
        DependencyGraph graph = new DependencyGraph();
        graph.build(reg);

        assertThrows(VoyagerException.class, () -> graph.transitiveDependents("NOPE"));
        assertThrows(VoyagerException.class, () -> graph.transitiveDependencies("NOPE"));
    }

    private static DiscoveredPlugin plugin(String id, Dependency... deps) throws Exception {
        return plugin(id, "1.0.0", deps);
    }

    private static DiscoveredPlugin plugin(String id, String version, Dependency... deps) throws Exception {
        PluginDescriptor d = new PluginDescriptor(id, id, version, null, false,
                List.of(deps), List.of(), List.of());
        PluginClassLoader cl = new PluginClassLoader(new URL[0]);
        return new DiscoveredPlugin(d, Path.of("/tmp/" + id), cl);
    }

    private static Dependency dep(String id) {
        return new Dependency(id, null);
    }
}
