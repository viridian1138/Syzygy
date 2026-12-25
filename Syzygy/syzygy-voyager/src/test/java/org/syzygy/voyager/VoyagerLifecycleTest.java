/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.syzygy.voyager;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.voyager.fixtures.Recording;
import org.syzygy.voyager.fixtures.ServiceA;

public final class VoyagerLifecycleTest {

    private VoyagerLifecycleTest() {}

    public static void testStartOrderAndServiceVisibilityAndStop() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-life");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            writePlugin(root.resolve("a"), "A", "1.0.0", true,
                    "org.syzygy.voyager.fixtures.ActivatorA", "");
            writePlugin(root.resolve("b"), "B", "1.0.0", true,
                    "org.syzygy.voyager.fixtures.ActivatorB",
                    "  \"requires\": [{\"id\":\"A\",\"version\":\"[1.0.0,2.0.0)\"}]\n");
            copyFixturesToPlugin(root, root.resolve("a"));
            copyFixturesToPlugin(root, root.resolve("b"));

            Voyager v = new Voyager();
            props.set(Voyager.PLUGINS_DIR_PROPERTY, root.toString());
            v.start(props);

            List<String> events = Recording.snapshot();
            assertTrue(events.indexOf("start:A") >= 0 && events.indexOf("start:B") > events.indexOf("start:A"),
                    "A before B: " + events);
            assertTrue(events.contains("B.sawA=A"), "B saw A service: " + events);
            assertEquals(PluginState.ACTIVE, v.stateOf("A"));
            assertEquals(PluginState.ACTIVE, v.stateOf("B"));
            assertNotNull(v.serviceRegistry().get(ServiceA.class));

            VoyagerException e = assertThrows(VoyagerException.class, () -> v.stopPlugin("A"));
            assertTrue(e.getMessage().contains("active dependents"), e.getMessage());
            assertTrue(e.getMessage().contains("B"), e.getMessage());
            assertEquals(PluginState.ACTIVE, v.stateOf("A"));
            assertNotNull(v.serviceRegistry().get(ServiceA.class));

            v.stopPlugin("B");
            v.stopPlugin("A");
            assertEquals(PluginState.STOPPED, v.stateOf("A"));
            assertNull(v.serviceRegistry().get(ServiceA.class));
            List<String> after = Recording.snapshot();
            assertTrue(after.contains("stop:B") && after.contains("stop:A"), after.toString());
            assertTrue(after.indexOf("stop:B") < after.indexOf("stop:A"), "B stopped before A: " + after);
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    public static void testActivatorFailureMarksFailedAndSkipsDependents() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-fail");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            writePlugin(root.resolve("c"), "C", "1.0.0", true,
                    "org.syzygy.voyager.fixtures.ActivatorBoom", "");
            writePlugin(root.resolve("d"), "D", "1.0.0", true,
                    "org.syzygy.voyager.fixtures.ActivatorB",
                    "  \"requires\": [{\"id\":\"C\"}]\n");
            copyFixturesToPlugin(root, root.resolve("c"));
            copyFixturesToPlugin(root, root.resolve("d"));

            Voyager v = new Voyager();
            props.set(Voyager.PLUGINS_DIR_PROPERTY, root.toString());
            VoyagerException ex = assertThrows(VoyagerException.class, () -> v.start(props));
            assertTrue(ex.getMessage().contains("C"), ex.getMessage());
            assertEquals(PluginState.FAILED, v.stateOf("C"));
            assertTrue(v.stateOf("D") != PluginState.ACTIVE, "D should not be ACTIVE, was " + v.stateOf("D"));
            List<String> events = Recording.snapshot();
            assertTrue(events.contains("start:C"), events.toString());
            assertTrue(!events.contains("start:B"), "dependent must not start: " + events);
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    public static void testStartPluginRequiresActiveDependency() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-dep");
        try {
            writePlugin(root.resolve("a"), "A", "1.0.0", false,
                    "org.syzygy.voyager.fixtures.ActivatorA", "");
            writePlugin(root.resolve("b"), "B", "1.0.0", false,
                    "org.syzygy.voyager.fixtures.ActivatorB",
                    "  \"requires\": [{\"id\":\"A\"}]\n");
            copyFixturesToPlugin(root, root.resolve("a"));
            copyFixturesToPlugin(root, root.resolve("b"));
            Voyager v = new Voyager();
            v.discover(root);
            VoyagerException ex = assertThrows(VoyagerException.class, () -> v.startPlugin("B"));
            assertTrue(ex.getMessage().contains("not ACTIVE"), ex.getMessage());
            assertTrue(ex.getMessage().contains("A"), ex.getMessage());
            assertEquals(PluginState.DISCOVERED, v.stateOf("B"));
        } finally {
            deleteTree(root);
        }
    }

    private static void writePlugin(Path dir, String id, String version, boolean autoStart,
                                    String activator, String extra) throws IOException {
        Files.createDirectories(dir);
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append("  \"id\": \"").append(id).append("\",\n");
        sb.append("  \"version\": \"").append(version).append("\",\n");
        sb.append("  \"activator\": \"").append(activator).append("\",\n");
        sb.append("  \"autoStart\": ").append(autoStart);
        if (extra != null && !extra.isBlank()) {
            sb.append(",\n").append(extra.stripTrailing());
        }
        sb.append("\n}\n");
        Files.writeString(dir.resolve("plugin.json"), sb.toString(), StandardCharsets.UTF_8);
    }

    private static void copyFixturesToPlugin(Path root, Path pluginDir) throws Exception {
        // Compile fixtures once into root/fixture-bin, then copy into plugin dir.
        Path bin = root.resolve("fixture-bin");
        if (!Files.isDirectory(bin)) {
            compileFixtures(root, bin);
        }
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
        List<String> sources = new java.util.ArrayList<>();
        try (Stream<Path> s = Files.list(srcDir)) {
            s.filter(p -> p.toString().endsWith(".java")).forEach(p -> sources.add(p.toString()));
        }
        Files.createDirectories(out);
        List<String> cmd = new java.util.ArrayList<>();
        cmd.add(findJavac().toString());
        cmd.add("-encoding"); cmd.add("UTF-8");
        cmd.add("-cp"); cmd.add(System.getProperty("java.class.path"));
        cmd.add("-d"); cmd.add(out.toString());
        cmd.addAll(sources);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String outText = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int rc = p.waitFor();
        if (rc != 0) {
            throw new RuntimeException("fixture compile failed:\n" + outText);
        }
    }

    private static Path findFixtureSrc() {
        Path[] candidates = {
                Path.of("syzygy-voyager/src/test/java/org/syzygy/voyager/fixtures"),
                Path.of("build/syzygy-voyager/src/test/java/org/syzygy/voyager/fixtures"),
                Path.of("../syzygy-voyager/src/test/java/org/syzygy/voyager/fixtures")
        };
        for (Path c : candidates) {
            if (Files.isDirectory(c)) return c.toAbsolutePath().normalize();
        }
        throw new IllegalStateException("Cannot find fixture source dir from " + Path.of("").toAbsolutePath());
    }

    private static Path findJavac() {
        String home = System.getProperty("java.home");
        if (home != null) {
            Path j = Path.of(home, "bin", "javac");
            if (Files.isExecutable(j)) return j;
            j = Path.of(home, "..", "bin", "javac").normalize();
            if (Files.isExecutable(j)) return j;
        }
        return Path.of("javac");
    }

    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) { } });
        }
    }
}
