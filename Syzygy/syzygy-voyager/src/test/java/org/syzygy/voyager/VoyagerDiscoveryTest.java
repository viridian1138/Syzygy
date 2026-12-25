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

/**
 * Tests for Voyager plugin discovery.
 */
public final class VoyagerDiscoveryTest {

    private VoyagerDiscoveryTest() {
        // static test methods only
    }

    public static void testDiscoversValidPluginAndIgnoresEmptyDir() throws Exception {
        Path root = newTempDir("voyager-discovery-valid");
        try {
            writePlugin(root.resolve("b-plugin"), "{\n  \"id\": \"org.example.b\",\n  \"version\": \"1.0.0\"\n}\n");
            writePlugin(root.resolve("a-plugin"), "{\n  \"id\": \"org.example.a\",\n  \"version\": \"1.0.0\"\n}\n");
            Files.createDirectories(root.resolve("empty-dir"));

            Voyager voyager = new Voyager();
            voyager.discover(root);

            PluginRegistry registry = voyager.registry();
            assertEquals(1 + 0 + 1, registry.size());
            assertEquals(2, registry.size());
            assertNotNull(registry.getById("org.example.a"));
            assertNotNull(registry.getById("org.example.b"));
            assertNull(registry.getById("org.example.missing"));

            List<DiscoveredPlugin> all = registry.listAll();
            assertEquals(2, all.size());
            assertEquals("org.example.a", all.get(0).descriptor().id());
            assertEquals("org.example.b", all.get(1).descriptor().id());
            assertEquals(PluginState.DISCOVERED, all.get(0).state());
            assertNotNull(all.get(0).classLoader());
        } finally {
            deleteTree(root);
        }
    }

    public static void testDuplicateIdFailsWithBothPaths() throws Exception {
        Path root = newTempDir("voyager-discovery-dup");
        try {
            writePlugin(root.resolve("dir1"), "{\n  \"id\": \"org.example.dup\",\n  \"version\": \"1.0.0\"\n}\n");
            writePlugin(root.resolve("dir2"), "{\n  \"id\": \"org.example.dup\",\n  \"version\": \"1.0.0\"\n}\n");

            Voyager voyager = new Voyager();
            VoyagerException e = assertThrows(VoyagerException.class, () -> voyager.discover(root));
            assertTrue(e.getMessage().contains("Duplicate plugin id"), e.getMessage());
            assertTrue(e.getMessage().contains("org.example.dup"), e.getMessage());
            assertTrue(e.getMessage().contains("dir1"), e.getMessage());
            assertTrue(e.getMessage().contains("dir2"), e.getMessage());
        } finally {
            deleteTree(root);
        }
    }

    public static void testMalformedJsonFailsDescriptively() throws Exception {
        Path root = newTempDir("voyager-discovery-bad");
        try {
            writePlugin(root.resolve("bad"), "{\n  \"id\": \"org.example.bad\",\n  \"version\": \"1.0.0\" \n} trailing\n");

            Voyager voyager = new Voyager();
            VoyagerException e = assertThrows(VoyagerException.class, () -> voyager.discover(root));
            assertTrue(e.getMessage().contains("Malformed plugin descriptor"), e.getMessage());
            assertTrue(e.getMessage().contains("Trailing garbage"), e.getMessage());
        } finally {
            deleteTree(root);
        }
    }

    public static void testDiscoveryIsReadOnly() throws Exception {
        Path root = newTempDir("voyager-discovery-readonly");
        try {
            String json = "{\n  \"id\": \"org.example.readonly\",\n  \"version\": \"1.0.0\",\n  \"activator\": \"com.example.DoesNotExist\"\n}\n";
            Path dir = writePlugin(root.resolve("p"), json);

            Voyager voyager = new Voyager();
            voyager.discover(root);

            DiscoveredPlugin p = voyager.registry().getById("org.example.readonly");
            assertNotNull(p);
            assertEquals(PluginState.DISCOVERED, p.state());
            // descriptor file unchanged
            assertEquals(json, Files.readString(dir.resolve("plugin.json"), StandardCharsets.UTF_8));
        } finally {
            deleteTree(root);
        }
    }

    public static void testClassLoaderExposesPluginResources() throws Exception {
        Path root = newTempDir("voyager-discovery-cl");
        try {
            Path dir = writePlugin(root.resolve("p"), "{\n  \"id\": \"org.example.res\",\n  \"version\": \"1.0.0\"\n}\n");
            Files.writeString(dir.resolve("hello.txt"), "hello", StandardCharsets.UTF_8);

            Voyager voyager = new Voyager();
            voyager.discover(root);
            DiscoveredPlugin p = voyager.registry().getById("org.example.res");
            assertNotNull(p);
            assertNotNull(p.classLoader().findResource("hello.txt"));
        } finally {
            deleteTree(root);
        }
    }

    private static Path writePlugin(Path dir, String json) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("plugin.json"), json, StandardCharsets.UTF_8);
        return dir;
    }

    private static Path newTempDir(String prefix) throws IOException {
        return Files.createTempDirectory(prefix);
    }

    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    // best-effort cleanup for test temp dirs
                }
            });
        }
    }
}
