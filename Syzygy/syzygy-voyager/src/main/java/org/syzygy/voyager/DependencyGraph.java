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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.syzygy.core.plugin.Dependency;
import org.syzygy.core.plugin.PluginDescriptor;

/**
 * Plugin dependency graph and deterministic topological ordering.
 */
public final class DependencyGraph {

    private final Map<String, Set<String>> depsById = new LinkedHashMap<>();
    private final Map<String, Set<String>> directDependentsById = new LinkedHashMap<>();
    private final List<String> missing = new ArrayList<>();
    private final List<String> versionMismatches = new ArrayList<>();
    private CycleResult cycle = CycleResult.none();
    private List<String> order = Collections.emptyList();
    private boolean built;

    public void build(PluginRegistry registry) {
        if (registry == null) {
            throw new VoyagerException("registry must not be null");
        }
        depsById.clear();
        directDependentsById.clear();
        missing.clear();
        versionMismatches.clear();
        cycle = CycleResult.none();
        order = Collections.emptyList();
        built = true;

        List<DiscoveredPlugin> plugins = registry.listAll();
        for (DiscoveredPlugin p : plugins) {
            String id = p.descriptor().id();
            depsById.put(id, new LinkedHashSet<>());
            directDependentsById.put(id, new LinkedHashSet<>());
        }

        for (DiscoveredPlugin p : plugins) {
            PluginDescriptor d = p.descriptor();
            for (Dependency dep : d.requires()) {
                String depId = dep.id();
                DiscoveredPlugin target = registry.getById(depId);
                if (target == null) {
                    missing.add(d.id() + " -> " + depId);
                    continue;
                }
                if (dep.versionRange() != null && !dep.versionRange().contains(target.descriptor().version())) {
                    versionMismatches.add(d.id() + " -> " + depId + " (required " + dep.versionRange()
                            + ", found " + target.descriptor().version() + ")");
                    continue;
                }
                depsById.get(d.id()).add(depId);
                directDependentsById.get(depId).add(d.id());
            }
        }

        cycle = computeCycle();
        if (missing.isEmpty() && versionMismatches.isEmpty() && !cycle.hasCycle()) {
            order = computeStartOrder();
        }
    }

    public List<String> startOrder() {
        ensureBuilt();
        if (!missing.isEmpty() || !versionMismatches.isEmpty()) {
            throw new VoyagerException("Cannot compute start order: " + problemSummary());
        }
        if (cycle.hasCycle()) {
            throw new VoyagerException("Cannot compute start order: dependency cycle " + cycle.path());
        }
        return order;
    }

    public List<String> missingDependencies() {
        ensureBuilt();
        return Collections.unmodifiableList(new ArrayList<>(missing));
    }

    public List<String> dependencyVersionMismatches() {
        ensureBuilt();
        return Collections.unmodifiableList(new ArrayList<>(versionMismatches));
    }

    public CycleResult cycleCheck() {
        ensureBuilt();
        return cycle;
    }

    public Set<String> directDependents(String id) {
        ensureBuilt();
        ensureKnown(id);
        return copySet(directDependentsById.get(id));
    }

    public Set<String> transitiveDependents(String id) {
        ensureBuilt();
        ensureKnown(id);
        Set<String> out = new LinkedHashSet<>();
        Deque<String> q = new ArrayDeque<>();
        for (String d : sorted(directDependentsById.get(id))) {
            q.addLast(d);
        }
        while (!q.isEmpty()) {
            String cur = q.removeFirst();
            if (!out.add(cur)) {
                continue;
            }
            for (String next : sorted(directDependentsById.get(cur))) {
                if (!out.contains(next)) {
                    q.addLast(next);
                }
            }
        }
        return Collections.unmodifiableSet(out);
    }

    public Set<String> dependenciesOf(String id) {
        ensureBuilt();
        ensureKnown(id);
        return copySet(depsById.get(id));
    }

    public Set<String> transitiveDependencies(String id) {
        ensureBuilt();
        ensureKnown(id);
        Set<String> out = new LinkedHashSet<>();
        Deque<String> q = new ArrayDeque<>();
        for (String d : sorted(depsById.get(id))) {
            q.addLast(d);
        }
        while (!q.isEmpty()) {
            String cur = q.removeFirst();
            if (!out.add(cur)) {
                continue;
            }
            Set<String> nexts = depsById.get(cur);
            if (nexts == null) {
                continue;
            }
            for (String next : sorted(nexts)) {
                if (!out.contains(next)) {
                    q.addLast(next);
                }
            }
        }
        return Collections.unmodifiableSet(out);
    }

    private List<String> computeStartOrder() {
        Map<String, Integer> indegree = new LinkedHashMap<>();
        for (String id : depsById.keySet()) {
            indegree.put(id, depsById.get(id).size());
        }
        List<String> ready = new ArrayList<>();
        for (Map.Entry<String, Integer> e : indegree.entrySet()) {
            if (e.getValue().intValue() == 0) {
                ready.add(e.getKey());
            }
        }
        Collections.sort(ready);

        List<String> result = new ArrayList<>();
        while (!result.isEmpty() || !ready.isEmpty()) {
            if (ready.isEmpty()) {
                break;
            }
            Collections.sort(ready);
            String next = ready.remove(0);
            result.add(next);
            List<String> dependents = new ArrayList<>(directDependentsById.get(next));
            Collections.sort(dependents);
            for (String dependent : dependents) {
                indegree.put(dependent, indegree.get(dependent) - 1);
                if (indegree.get(dependent).intValue() == 0) {
                    ready.add(dependent);
                }
            }
        }
        // If unresolved by this point and no cycle/missing reported, keep deterministic fallback.
        if (result.size() != depsById.size()) {
            for (String id : depsById.keySet()) {
                if (!result.contains(id)) {
                    result.add(id);
                }
            }
        }
        return Collections.unmodifiableList(result);
    }

    private CycleResult computeCycle() {
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        Deque<String> stack = new ArrayDeque<>();
        for (String id : depsById.keySet()) {
            if (visited.contains(id)) {
                continue;
            }
            List<String> found = dfsCycle(id, visiting, visited, stack);
            if (found != null) {
                return CycleResult.of(found);
            }
        }
        return CycleResult.none();
    }

    private List<String> dfsCycle(String id, Set<String> visiting, Set<String> visited, Deque<String> stack) {
        visiting.add(id);
        stack.addLast(id);
        List<String> deps = new ArrayList<>(depsById.getOrDefault(id, Collections.emptySet()));
        Collections.sort(deps);
        for (String dep : deps) {
            if (!depsById.containsKey(dep)) {
                continue; // missing handled separately
            }
            if (visiting.contains(dep)) {
                return extractCyclePath(stack, dep);
            }
            if (!visited.contains(dep)) {
                List<String> found = dfsCycle(dep, visiting, visited, stack);
                if (found != null) {
                    return found;
                }
            }
        }
        stack.removeLast();
        visiting.remove(id);
        visited.add(id);
        return null;
    }

    private static List<String> extractCyclePath(Deque<String> stack, String start) {
        List<String> path = new ArrayList<>();
        boolean inCycle = false;
        for (String s : stack) {
            if (s.equals(start)) {
                inCycle = true;
            }
            if (inCycle) {
                path.add(s);
            }
        }
        path.add(start);
        return path;
    }

    private void ensureBuilt() {
        if (!built) {
            throw new IllegalStateException("DependencyGraph.build() must be called first");
        }
    }

    private void ensureKnown(String id) {
        if (!depsById.containsKey(id)) {
            throw new VoyagerException("Unknown plugin id: " + id);
        }
    }

    private static Set<String> copySet(Set<String> source) {
        if (source == null) {
            return Collections.emptySet();
        }
        List<String> list = sorted(source);
        return Collections.unmodifiableSet(new LinkedHashSet<>(list));
    }

    private static List<String> sorted(Set<String> source) {
        List<String> list = new ArrayList<>(source);
        Collections.sort(list);
        return list;
    }

    private String problemSummary() {
        StringBuilder sb = new StringBuilder();
        if (!missing.isEmpty()) {
            sb.append("missing dependencies ").append(missing);
        }
        if (!versionMismatches.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append("version mismatches ").append(versionMismatches);
        }
        return sb.toString();
    }
}
