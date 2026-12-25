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
import org.syzygy.core.plugin.StopValidation;
import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.voyager.fixtures.Recording;

public final class VoyagerValidationHooksTest {

    private VoyagerValidationHooksTest() {
    }

    public static void testValidateStopReportsWellKnownPointsAndIsSideEffectFree() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-validation");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            setupWorkversePlugins(root);
            Voyager voyager = startVoyager(root, props);

            StopValidation room = voyager.validateStop("Room");
            assertEquals(List.of("Dependent", "Room"), room.affected());
            assertTrue(room.removesVirtualRoomPoint());
            assertFalse(room.removesVirtualToolPoint());
            assertTrue(room.warnings().stream().anyMatch(w -> w.contains(WellKnownUsagePoints.VIRTUAL_ROOM)));

            StopValidation tool = voyager.validateStop("Tool");
            assertEquals(List.of("Dependent", "Tool"), tool.affected());
            assertFalse(tool.removesVirtualRoomPoint());
            assertTrue(tool.removesVirtualToolPoint());
            assertTrue(tool.warnings().stream().anyMatch(w -> w.contains(WellKnownUsagePoints.VIRTUAL_TOOL)));

            StopValidation dependent = voyager.validateStop("Dependent");
            assertEquals(List.of("Dependent"), dependent.affected());
            assertFalse(dependent.removesVirtualRoomPoint());
            assertFalse(dependent.removesVirtualToolPoint());

            assertEquals(PluginState.ACTIVE, voyager.stateOf("Room"));
            assertEquals(PluginState.ACTIVE, voyager.stateOf("Tool"));
            assertEquals(PluginState.ACTIVE, voyager.stateOf("Dependent"));
            assertEquals(List.of("start:Room", "start:Tool", "start:Dependent"), Recording.snapshot());
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    public static void testHooksRunBeforeActivatorStopAndExceptionsAreBestEffort() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-hooks");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            setupWorkversePlugins(root);
            Voyager voyager = startVoyager(root, props);

            voyager.registerPreStopHook(id -> Recording.add("hook:" + id));
            voyager.registerPreStopHook(id -> {
                throw new RuntimeException("hook failed");
            });

            Recording.clear();
            voyager.stopRecursive("Room");

            assertEquals(List.of("hook:Dependent", "stop:Dependent", "hook:Room", "stop:Room"),
                    Recording.snapshot());
            assertEquals(PluginState.STOPPED, voyager.stateOf("Dependent"));
            assertEquals(PluginState.STOPPED, voyager.stateOf("Room"));
            assertEquals(PluginState.ACTIVE, voyager.stateOf("Tool"));
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    public static void testPluginContextCanRegisterPreStopHook() throws Exception {
        Recording.clear();
        Path root = Files.createTempDirectory("voyager-ctx-hook");
        try {
            writePlugin(root.resolve("Hooky"),
                    "{\n  \"id\":\"Hooky\",\"version\":\"1.0.0\",\"autoStart\":false,"
                            + "\"activator\":\"org.syzygy.voyager.fixtures.ActivatorHooky\"\n}\n");

            Voyager voyager = new Voyager();
            voyager.discover(root);
            voyager.startPlugin("Hooky");
            Recording.clear();

            voyager.stopPlugin("Hooky");
            assertEquals(List.of("ctx-hook:Hooky", "stop:Hooky"), Recording.snapshot());
        } finally {
            deleteTree(root);
        }
    }

    private static Voyager startVoyager(Path root, GlobalProperties props) {
        props.set(Voyager.PLUGINS_DIR_PROPERTY, root.toString());
        Voyager voyager = new Voyager();
        voyager.start(props);
        return voyager;
    }

    private static void setupWorkversePlugins(Path root) throws IOException {
        writePlugin(root.resolve("room"),
                "{\n  \"id\":\"Room\",\"version\":\"1.0.0\",\"autoStart\":true,"
                        + "\"activator\":\"org.syzygy.voyager.fixtures.ActivatorRoom\","
                        + "\"usagePoints\":[{\"id\":\"" + WellKnownUsagePoints.VIRTUAL_ROOM + "\","
                        + "\"name\":\"Virtual Room\"}]\n}\n");
        writePlugin(root.resolve("tool"),
                "{\n  \"id\":\"Tool\",\"version\":\"1.0.0\",\"autoStart\":true,"
                        + "\"activator\":\"org.syzygy.voyager.fixtures.ActivatorTool\","
                        + "\"usagePoints\":[{\"id\":\"" + WellKnownUsagePoints.VIRTUAL_TOOL + "\","
                        + "\"name\":\"Virtual Tool\"}]\n}\n");
        writePlugin(root.resolve("dep"),
                "{\n  \"id\":\"Dependent\",\"version\":\"1.0.0\",\"autoStart\":true,"
                        + "\"activator\":\"org.syzygy.voyager.fixtures.ActivatorDependent\","
                        + "\"requires\":[{\"id\":\"Room\"},{\"id\":\"Tool\"}]\n}\n");
    }

    private static void writePlugin(Path dir, String json) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("plugin.json"), json, StandardCharsets.UTF_8);
    }

    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        }
    }
}
