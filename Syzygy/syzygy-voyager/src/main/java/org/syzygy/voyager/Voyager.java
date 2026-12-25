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

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.PreStopHook;
import org.syzygy.core.json.JsonException;
import org.syzygy.core.json.PluginJsonParser;
import org.syzygy.core.plugin.Dependency;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginDescriptor;
import org.syzygy.core.plugin.StopPlan;
import org.syzygy.core.plugin.StopValidation;
import org.syzygy.core.plugin.UsagePointDeclaration;
import org.syzygy.core.plugin.VoyagerAdmin;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.usage.WellKnownUsagePoints;

/**
 * Plugin discovery and lifecycle manager.
 */
public final class Voyager {

    public static final String PLUGINS_DIR_PROPERTY = "syzygy.plugins.dir";

    private final Object lock = new Object();
    private final PluginRegistry registry = new PluginRegistry();
    private final Map<String, PluginActivator> activators = new LinkedHashMap<>();
    private final ServiceRegistry services = new ServiceRegistry();
    private final UsageRegistryImpl usageRegistry = new UsageRegistryImpl();
    private final VoyagerAdminImpl admin = new VoyagerAdminImpl(this);
    private final List<PreStopHookEntry> preStopHooks = new ArrayList<>();
    private GlobalProperties properties = GlobalProperties.getInstance();

    public Voyager() {
        services.register("syzygy.voyager", VoyagerAdmin.class, admin);
        services.register("syzygy.voyager", UsageRegistry.class, usageRegistry);
        usageRegistry.setInstantiator(this::instantiateUsageClass);
    }

    /**
     * Scans a plugins directory and builds the in-memory registry.
     *
     * @param pluginsDir plugins root directory
     */
    public void discover(Path pluginsDir) {
        synchronized (lock) {
            if (pluginsDir == null) {
                throw new VoyagerException("pluginsDir must not be null");
            }
            if (!Files.exists(pluginsDir)) {
                return;
            }
            if (!Files.isDirectory(pluginsDir)) {
                throw new VoyagerException("Plugins path is not a directory: " + pluginsDir);
            }

            List<Path> subdirs = listSubdirectories(pluginsDir);
            for (Path dir : subdirs) {
                Path descriptorFile = dir.resolve("plugin.json");
                if (!Files.exists(descriptorFile)) {
                    System.err.println("[voyager][debug] Skipping directory without plugin.json: " + dir);
                    continue;
                }
            PluginDescriptor descriptor = readDescriptor(descriptorFile);
            String id = descriptor.id();
            DiscoveredPlugin existing = registry.getById(id);
            if (existing != null) {
                if (existing.location().toAbsolutePath().normalize().equals(dir.toAbsolutePath().normalize())) {
                    continue;
                }
                throw new VoyagerException("Duplicate plugin id '" + id + "' at "
                        + existing.location() + " and " + dir);
            }
            PluginClassLoader classLoader = createClassLoader(dir, id);
            registry.add(new DiscoveredPlugin(descriptor, dir, classLoader));
            }
        }
    }

    /**
     * Starts Voyager: discovers plugins from configured directory and starts autoStart plugins in dependency order.
     */
    public List<String> start(GlobalProperties globalProperties) {
        synchronized (lock) {
            this.properties = globalProperties == null ? GlobalProperties.getInstance() : globalProperties;
            Path pluginsDir = resolvePluginsDir();
            if (Boolean.getBoolean("syzygy.voyager.debug")) {
                System.out.println("[voyager] plugins dir: " + pluginsDir.toAbsolutePath().normalize());
            }
            discover(pluginsDir);
            return startAutoStartPlugins();
        }
    }

    private Path resolvePluginsDir() {
        String configured = this.properties.get(PLUGINS_DIR_PROPERTY);
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured);
        }
        Path runtime = Paths.get("plugins-runtime");
        if (Files.isDirectory(runtime)) {
            return runtime;
        }
        return Paths.get("plugins");
    }

    public List<String> startAutoStartPlugins() {
        synchronized (lock) {
            DependencyGraph graph = new DependencyGraph();
            graph.build(registry);
            List<String> order = graph.startOrder();
            List<String> started = new ArrayList<>();
            List<String> failures = new ArrayList<>();
            for (String id : order) {
                DiscoveredPlugin plugin = registry.getById(id);
                if (plugin == null || !plugin.descriptor().autoStart()) {
                    continue;
                }
                if (!dependenciesActive(plugin.descriptor())) {
                    String msg = "Plugin '" + id + "' not started because a required dependency is not ACTIVE";
                    failures.add(msg);
                    System.err.println("[voyager] " + msg);
                    continue;
                }
                try {
                    startPluginLocked(id);
                    started.add(id);
                } catch (VoyagerException e) {
                    failures.add(id + ": " + e.getMessage());
                    System.err.println("[voyager] Failed to start plugin '" + id + "': " + e.getMessage());
                }
            }
            if (!failures.isEmpty()) {
                throw new VoyagerException("Startup failures: " + failures);
            }
            return started;
        }
    }

    public void startPlugin(String id) {
        synchronized (lock) {
            startPluginLocked(id);
        }
    }

    public void stopPlugin(String id) {
        synchronized (lock) {
            stopPluginLocked(id, false);
        }
    }

    public List<String> getRecursiveStopSet(String pluginId) {
        synchronized (lock) {
            DiscoveredPlugin target = requirePlugin(pluginId);
            DependencyGraph graph = new DependencyGraph();
            graph.build(registry);
            List<String> result = new ArrayList<>();
            result.add(pluginId);
            result.addAll(graph.transitiveDependents(pluginId));
            Collections.sort(result);
            // ensure stable unique
            List<String> unique = new ArrayList<>();
            for (String s : result) { if (!unique.contains(s)) unique.add(s); }
            return Collections.unmodifiableList(unique);
        }
    }

    public StopPlan planStop(String pluginId) {
        synchronized (lock) {
            DiscoveredPlugin target = requirePlugin(pluginId);
            DependencyGraph graph = new DependencyGraph();
            graph.build(registry);
            List<String> stopOrder = computeStopOrder(pluginId, graph);
            List<String> activeAffected = new ArrayList<>();
            List<String> skipped = new ArrayList<>();
            for (String id : stopOrder) {
                DiscoveredPlugin p = registry.getById(id);
                if (p != null && p.state() == PluginState.ACTIVE) {
                    activeAffected.add(id);
                } else {
                    skipped.add(id);
                }
            }
            // plan must be side-effect free
            return new StopPlan(pluginId, stopOrder, activeAffected, skipped);
        }
    }

    public void stopRecursive(String pluginId) {
        synchronized (lock) {
            StopPlan plan = planStop(pluginId);
            for (String id : plan.stopOrder()) {
                DiscoveredPlugin p = registry.getById(id);
                if (p != null && p.state() == PluginState.ACTIVE) {
                    stopPluginLocked(id, true);
                }
            }
        }
    }

    public StopValidation validateStop(String pluginId) {
        synchronized (lock) {
            StopPlan plan = planStop(pluginId);
            boolean removesVirtualRoomPoint = false;
            boolean removesVirtualToolPoint = false;
            for (String id : plan.stopOrder()) {
                DiscoveredPlugin plugin = registry.getById(id);
                if (plugin == null) {
                    continue;
                }
                for (UsagePointDeclaration point : plugin.descriptor().usagePoints()) {
                    if (WellKnownUsagePoints.VIRTUAL_ROOM.equals(point.id())) {
                        removesVirtualRoomPoint = true;
                    }
                    if (WellKnownUsagePoints.VIRTUAL_TOOL.equals(point.id())) {
                        removesVirtualToolPoint = true;
                    }
                }
            }
            List<String> warnings = new ArrayList<>();
            if (removesVirtualRoomPoint) {
                warnings.add("Stop set removes Virtual Room usage point " + WellKnownUsagePoints.VIRTUAL_ROOM);
            }
            if (removesVirtualToolPoint) {
                warnings.add("Stop set removes Virtual Tool usage point " + WellKnownUsagePoints.VIRTUAL_TOOL);
            }
            return new StopValidation(plan.stopOrder(), removesVirtualRoomPoint, removesVirtualToolPoint, warnings);
        }
    }

    public void registerPreStopHook(PreStopHook hook) {
        registerPreStopHook(null, hook);
    }

    void registerPreStopHook(String ownerPluginId, PreStopHook hook) {
        Objects.requireNonNull(hook, "hook");
        synchronized (lock) {
            preStopHooks.add(new PreStopHookEntry(ownerPluginId, hook));
        }
    }

    private List<String> computeStopOrder(String pluginId, DependencyGraph graph) {
        // dependents first, target last; dependents in reverse dependency start order
        List<String> order;
        try {
            order = graph.startOrder();
        } catch (VoyagerException e) {
            // if graph invalid, fall back to transitive dependents only
            order = new ArrayList<>(graph.dependenciesOf(pluginId));
            order.add(pluginId);
        }
        Set<String> set = new LinkedHashSet<>();
        set.add(pluginId);
        set.addAll(graph.transitiveDependents(pluginId));
        List<String> reversed = new ArrayList<>(order);
        Collections.reverse(reversed);
        List<String> result = new ArrayList<>();
        for (String id : reversed) {
            if (set.contains(id)) {
                result.add(id);
            }
        }
        if (!result.contains(pluginId)) {
            result.add(pluginId);
        }
        // move target to end
        result.remove(pluginId);
        result.add(pluginId);
        return result;
    }

    private void invokePreStopHooks(String pluginId) {
        List<PreStopHook> hooks = new ArrayList<>();
        synchronized (lock) {
            for (PreStopHookEntry entry : preStopHooks) {
                hooks.add(entry.hook());
            }
        }
        for (PreStopHook hook : hooks) {
            try {
                hook.beforeStop(pluginId);
            } catch (Throwable t) {
                System.err.println("[voyager] PreStopHook failed for plugin '" + pluginId + "': " + t.getMessage());
            }
        }
    }

    private void unregisterPreStopHooks(String pluginId) {
        synchronized (lock) {
            preStopHooks.removeIf(entry -> pluginId.equals(entry.ownerPluginId()));
        }
    }

    private void startPluginLocked(String id) {
        DiscoveredPlugin plugin = requirePlugin(id);
        if (plugin.state() == PluginState.ACTIVE) {
            return;
        }
        if (plugin.state() == PluginState.STARTING) {
            throw new VoyagerException("Plugin '" + id + "' is already starting");
        }
        PluginDescriptor d = plugin.descriptor();
        for (Dependency dep : d.requires()) {
            DiscoveredPlugin depPlugin = registry.getById(dep.id());
            if (depPlugin == null || depPlugin.state() != PluginState.ACTIVE) {
                throw new VoyagerException("Cannot start plugin '" + id
                        + "': required dependency '" + dep.id() + "' is not ACTIVE");
            }
            if (dep.versionRange() != null && !dep.versionRange().contains(depPlugin.descriptor().version())) {
                throw new VoyagerException("Cannot start plugin '" + id + "': dependency '" + dep.id()
                        + "' version " + depPlugin.descriptor().version() + " not in " + dep.versionRange());
            }
        }

        plugin.setState(PluginState.STARTING);
        String activatorName = d.activator();
        try {
            if (activatorName != null && !activatorName.isBlank()) {
                Class<?> raw = Class.forName(activatorName, true, plugin.classLoader());
                if (!PluginActivator.class.isAssignableFrom(raw)) {
                    throw new VoyagerException("Activator does not implement PluginActivator: " + activatorName);
                }
                @SuppressWarnings("unchecked")
                Class<? extends PluginActivator> activatorClass = (Class<? extends PluginActivator>) raw;
                PluginActivator activator = activatorClass.getDeclaredConstructor().newInstance();
                PluginContextImpl ctx = new PluginContextImpl(id, properties, services, usageRegistry, admin, this);
                activator.start(ctx);
                activators.put(id, activator);
            }
            registerUsagesForPlugin(plugin);
            plugin.setState(PluginState.ACTIVE);
        } catch (VoyagerException e) {
            plugin.setState(PluginState.FAILED);
            cleanupAfterFailure(id, plugin);
            throw e;
        } catch (Throwable t) {
            plugin.setState(PluginState.FAILED);
            cleanupAfterFailure(id, plugin);
            throw new VoyagerException("Failed to start plugin '" + id + "': " + t.getMessage(), t);
        }
    }

    private void stopPluginLocked(String id, boolean ignoreDependents) {
        DiscoveredPlugin plugin = requirePlugin(id);
        PluginState state = plugin.state();
        if (state == PluginState.STOPPED || state == PluginState.DISCOVERED || state == PluginState.FAILED) {
            if (state != PluginState.ACTIVE && state != PluginState.STARTING) {
                if (state == PluginState.FAILED) {
                    cleanupAfterFailure(id, plugin);
                    plugin.setState(PluginState.STOPPED);
                }
                return;
            }
        }
        if (!ignoreDependents) {
            List<String> activeDependents = activeDependentsOf(id);
            if (!activeDependents.isEmpty()) {
                throw new VoyagerException("Cannot stop plugin '" + id
                        + "' because active dependents exist: " + activeDependents);
            }
        }

        invokePreStopHooks(id);
        plugin.setState(PluginState.STOPPING);
        VoyagerException stopError = null;
        PluginActivator activator = activators.remove(id);
        if (activator != null) {
            try {
                activator.stop();
            } catch (Throwable t) {
                stopError = new VoyagerException("Plugin '" + id + "' activator.stop() failed: " + t.getMessage(), t);
            }
        }
        unregisterPreStopHooks(id);
        usageRegistry.unregisterPlugin(id);
        services.unregisterAll(id);
        closeClassLoader(plugin);
        plugin.setState(PluginState.STOPPED);
        if (stopError != null) {
            throw stopError;
        }
    }

    private List<String> activeDependentsOf(String id) {
        List<String> result = new ArrayList<>();
        for (DiscoveredPlugin p : registry.listAll()) {
            if (p.state() != PluginState.ACTIVE) {
                continue;
            }
            for (Dependency dep : p.descriptor().requires()) {
                if (id.equals(dep.id())) {
                    result.add(p.descriptor().id());
                    break;
                }
            }
        }
        return result;
    }

    private boolean dependenciesActive(PluginDescriptor d) {
        for (Dependency dep : d.requires()) {
            DiscoveredPlugin depPlugin = registry.getById(dep.id());
            if (depPlugin == null || depPlugin.state() != PluginState.ACTIVE) {
                return false;
            }
            if (dep.versionRange() != null && !dep.versionRange().contains(depPlugin.descriptor().version())) {
                return false;
            }
        }
        return true;
    }

    private void cleanupAfterFailure(String id, DiscoveredPlugin plugin) {
        activators.remove(id);
        usageRegistry.unregisterPlugin(id);
        services.unregisterAll(id);
        closeClassLoader(plugin);
    }

    private void registerUsagesForPlugin(DiscoveredPlugin plugin) {
        PluginDescriptor d = plugin.descriptor();
        List<String> points = new ArrayList<>();
        for (org.syzygy.core.plugin.UsagePointDeclaration up : d.usagePoints()) {
            points.add(up.id());
        }
        List<org.syzygy.core.usage.Usage> usages = new ArrayList<>();
        int index = 0;
        for (org.syzygy.core.plugin.UsageContribution c : d.usages()) {
            usages.add(new org.syzygy.core.usage.Usage(d.id() + "#" + index, c.usagePoint(), c.className(), c.attributes(), d.id()));
            index++;
        }
        usageRegistry.registerPlugin(d.id(), points, usages);
    }

    private Object instantiateUsageClass(org.syzygy.core.usage.Usage usage) throws Exception {
        if (usage == null) {
            throw new IllegalArgumentException("usage must not be null");
        }
        DiscoveredPlugin provider = requirePlugin(usage.providingPluginId());
        if (provider.state() != PluginState.ACTIVE) {
            throw new IllegalStateException("Providing plugin not ACTIVE: " + usage.providingPluginId());
        }
        ClassLoader cl = provider.classLoader();
        Class<?> cls = Class.forName(usage.className(), true, cl);
        return cls.getDeclaredConstructor().newInstance();
    }

    private static void closeClassLoader(DiscoveredPlugin plugin) {
        try {
            plugin.classLoader().close();
        } catch (IOException e) {
            System.err.println("[voyager] Failed to close classloader for '" + plugin.descriptor().id() + "': " + e.getMessage());
        }
    }

    private DiscoveredPlugin requirePlugin(String id) {
        DiscoveredPlugin plugin = registry.getById(id);
        if (plugin == null) {
            throw new VoyagerException("Unknown plugin id: " + id);
        }
        return plugin;
    }

    public PluginRegistry registry() {
        return registry;
    }

    public ServiceRegistry serviceRegistry() {
        return services;
    }

    public UsageRegistryImpl usageRegistry() {
        return usageRegistry;
    }

    public VoyagerAdminImpl admin() {
        return admin;
    }

    public PluginState stateOf(String id) {
        synchronized (lock) {
            DiscoveredPlugin p = registry.getById(id);
            return p == null ? null : p.state();
        }
    }

    private record PreStopHookEntry(String ownerPluginId, PreStopHook hook) {
    }

    private static List<Path> listSubdirectories(Path pluginsDir) {
        List<Path> result = new ArrayList<>();
        try (Stream<Path> stream = Files.list(pluginsDir)) {
            stream.filter(Files::isDirectory)
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .forEach(result::add);
        } catch (IOException e) {
            throw new VoyagerException("Failed to scan plugins directory: " + pluginsDir, e);
        }
        return result;
    }

    private static PluginDescriptor readDescriptor(Path descriptorFile) {
        String text;
        try {
            text = Files.readString(descriptorFile, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new VoyagerException("Failed to read plugin descriptor: " + descriptorFile, e);
        }
        try {
            return PluginJsonParser.parse(text);
        } catch (JsonException | IllegalArgumentException e) {
            throw new VoyagerException("Malformed plugin descriptor " + descriptorFile + ": " + e.getMessage(), e);
        }
    }

    private static PluginClassLoader createClassLoader(Path pluginDir, String pluginId) {
        List<URL> urls = new ArrayList<>();
        try {
            urls.add(pluginDir.toUri().toURL());
            collectJars(pluginDir, urls);
        } catch (IOException e) {
            throw new VoyagerException("Failed to prepare classloader for plugin '" + pluginId + "' at " + pluginDir, e);
        }
        return new PluginClassLoader(urls.toArray(new URL[0]));
    }

    private static void collectJars(Path dir, List<URL> urls) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> jars = new ArrayList<>();
            walk.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".jar"))
                    .sorted()
                    .forEach(jars::add);
            for (Path jar : jars) {
                try {
                    urls.add(jar.toUri().toURL());
                } catch (MalformedURLException e) {
                    throw new IOException("Bad jar URL for " + jar, e);
                }
            }
        }
    }
}
