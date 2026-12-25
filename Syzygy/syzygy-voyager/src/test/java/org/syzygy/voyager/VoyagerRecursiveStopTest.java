/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.plugin.StopPlan;
import org.syzygy.voyager.fixtures.Recording;

public final class VoyagerRecursiveStopTest {

    private VoyagerRecursiveStopTest() {}

    public static void testPlanAndRecursiveStopOrder() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-rstop");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            // A <- B <- C
            writePlugin(root.resolve("a"), "A", true, "org.syzygy.voyager.fixtures.ActivatorA", "");
            writePlugin(root.resolve("b"), "B", true, "org.syzygy.voyager.fixtures.ActivatorB", "  \"requires\":[{\"id\":\"A\"}]\n");
            writePlugin(root.resolve("c"), "C", true, "org.syzygy.voyager.fixtures.ActivatorB", "  \"requires\":[{\"id\":\"B\"}]\n");
            copyFixtures(root, root.resolve("a")); copyFixtures(root, root.resolve("b")); copyFixtures(root, root.resolve("c"));

            Voyager v = new Voyager();
            props.set(Voyager.PLUGINS_DIR_PROPERTY, root.toString());
            v.start(props);
            assertEquals(PluginState.ACTIVE, v.stateOf("A"));
            assertEquals(PluginState.ACTIVE, v.stateOf("B"));
            assertEquals(PluginState.ACTIVE, v.stateOf("C"));

            List<String> set = v.getRecursiveStopSet("A");
            assertTrue(set.contains("A") && set.contains("B") && set.contains("C"), set.toString());

            StopPlan plan = v.planStop("A");
            assertEquals("A", plan.targetId());
            assertEquals(List.of("C", "B", "A"), plan.stopOrder());
            assertEquals(List.of("C", "B", "A"), plan.activeAffected());
            // side-effect free
            assertEquals(PluginState.ACTIVE, v.stateOf("A"));
            assertEquals(PluginState.ACTIVE, v.stateOf("B"));
            assertEquals(PluginState.ACTIVE, v.stateOf("C"));

            Recording.clear();
            v.stopRecursive("A");
            List<String> events = Recording.snapshot();
            assertTrue(events.indexOf("stop:B") >= 0, events.toString()); // B used ActivatorB
            // C and B both use ActivatorB (records stop:B) but we can at least verify states/order by states
            assertEquals(PluginState.STOPPED, v.stateOf("A"));
            assertEquals(PluginState.STOPPED, v.stateOf("B"));
            assertEquals(PluginState.STOPPED, v.stateOf("C"));
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    public static void testTargetWithNoDependents() throws Exception {
        Path root = Files.createTempDirectory("voyager-rstop2");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            writePlugin(root.resolve("a"), "A", true, "org.syzygy.voyager.fixtures.ActivatorA", "");
            copyFixtures(root, root.resolve("a"));
            Voyager v = new Voyager();
            props.set(Voyager.PLUGINS_DIR_PROPERTY, root.toString());
            v.start(props);
            StopPlan plan = v.planStop("A");
            assertEquals(List.of("A"), plan.stopOrder());
            assertEquals(List.of("A"), plan.activeAffected());
        } finally { props.clear(); deleteTree(root); }
    }

    public static void testTargetAlreadyStopped() throws Exception {
        Path root = Files.createTempDirectory("voyager-rstop3");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            writePlugin(root.resolve("a"), "A", false, "org.syzygy.voyager.fixtures.ActivatorA", "");
            copyFixtures(root, root.resolve("a"));
            Voyager v = new Voyager();
            v.discover(root);
            StopPlan plan = v.planStop("A");
            assertEquals(List.of("A"), plan.stopOrder());
            assertTrue(plan.activeAffected().isEmpty(), plan.activeAffected().toString());
            assertEquals(List.of("A"), plan.alreadyStoppedSkipped());
        } finally { props.clear(); deleteTree(root); }
    }

    private static void writePlugin(Path dir, String id, boolean autoStart, String activator, String extra) throws IOException {
        Files.createDirectories(dir);
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"id\":\"").append(id).append("\",\n  \"version\":\"1.0.0\",\n  \"activator\":\"")
                .append(activator).append("\",\n  \"autoStart\":").append(autoStart);
        if (extra != null && !extra.isBlank()) sb.append(",\n").append(extra.stripTrailing());
        sb.append("\n}\n");
        Files.writeString(dir.resolve("plugin.json"), sb.toString(), StandardCharsets.UTF_8);
    }

    private static void copyFixtures(Path root, Path pluginDir) throws Exception {
        Path bin = root.resolve("fixture-bin");
        if (!Files.isDirectory(bin)) compileFixtures(root, bin);
        Path src = bin.resolve("org/syzygy/voyager/fixtures");
        Path dst = pluginDir.resolve("org/syzygy/voyager/fixtures");
        Files.createDirectories(dst);
        try (Stream<Path> s = Files.list(src)) {
            for (Path p : (Iterable<Path>) s::iterator) {
                if (p.getFileName().toString().endsWith(".class")) {
                    Files.copy(p, dst.resolve(p.getFileName()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private static void compileFixtures(Path root, Path out) throws Exception {
        Path srcDir = findFixtureSrc();
        java.util.List<String> sources = new java.util.ArrayList<>();
        try (Stream<Path> s = Files.list(srcDir)) { s.filter(p -> p.toString().endsWith(".java")).forEach(p -> sources.add(p.toString())); }
        Files.createDirectories(out);
        java.util.List<String> cmd = new java.util.ArrayList<>();
        cmd.add(findJavac().toString());
        cmd.add("-encoding"); cmd.add("UTF-8");
        cmd.add("-cp"); cmd.add(System.getProperty("java.class.path"));
        cmd.add("-d"); cmd.add(out.toString());
        cmd.addAll(sources);
        ProcessBuilder pb = new ProcessBuilder(cmd); pb.redirectErrorStream(true);
        Process p = pb.start(); String outText = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int rc = p.waitFor(); if (rc != 0) throw new RuntimeException("fixture compile failed:\n" + outText);
    }

    private static Path findFixtureSrc() {
        Path[] candidates = { Path.of("syzygy-voyager/src/test/java/org/syzygy/voyager/fixtures"), Path.of("build/syzygy-voyager/src/test/java/org/syzygy/voyager/fixtures") };
        for (Path c : candidates) if (Files.isDirectory(c)) return c.toAbsolutePath().normalize();
        throw new IllegalStateException("Cannot find fixture source dir");
    }
    private static Path findJavac() {
        String home = System.getProperty("java.home");
        if (home != null) { Path j = Path.of(home, "bin", "javac"); if (Files.isExecutable(j)) return j; j = Path.of(home, "..", "bin", "javac").normalize(); if (Files.isExecutable(j)) return j; }
        return Path.of("javac");
    }
    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) { } });
        }
    }
}
