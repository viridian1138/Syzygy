/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageRegistry;

public final class UsageRegistryTest {

    private UsageRegistryTest() {}

    public static void testListenersTrackActiveUsageSet() throws Exception {
        Path root = Files.createTempDirectory("voyager-usage");
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        try {
            writePlugin(root.resolve("p1"), "{\n  \"id\":\"P1\",\"version\":\"1.0.0\",\"autoStart\":false,\n" +
                    "  \"usagePoints\":[{\"id\":\"pt\",\"name\":\"Point\"}],\n" +
                    "  \"usages\":[{\"usagePoint\":\"pt\",\"class\":\"com.example.A\",\"attributes\":{\"k\":\"v\"}}]\n}\n");
            writePlugin(root.resolve("p2"), "{\n  \"id\":\"P2\",\"version\":\"1.0.0\",\"autoStart\":false,\n" +
                    "  \"usages\":[{\"usagePoint\":\"pt\",\"class\":\"com.example.B\"}]\n}\n");
            writePlugin(root.resolve("p3"), "{\n  \"id\":\"P3\",\"version\":\"1.0.0\",\"autoStart\":false,\n" +
                    "  \"usages\":[{\"usagePoint\":\"other\",\"class\":\"com.example.C\"}]\n}\n");

            Voyager v = new Voyager();
            v.discover(root);
            UsageRegistry reg = v.usageRegistry();

            final List<List<Usage>> seen = new java.util.ArrayList<>();
            final AtomicInteger otherCount = new AtomicInteger();
            org.syzygy.core.usage.UsageListener ptListener = (point, current) -> seen.add(current);
            reg.addUsageListener("pt", ptListener);
            reg.addUsageListener("pt", ptListener);
            assertEquals(1, ((UsageRegistryImpl) reg).listenerCount("pt"), "duplicate listener ignored");
            reg.addUsageListener("other", (point, current) -> otherCount.incrementAndGet());

            v.startPlugin("P1");
            assertEquals(1, seen.size());
            assertEquals(1, seen.get(0).size());
            Usage u = seen.get(0).get(0);
            assertEquals("pt", u.pointId());
            assertEquals("com.example.A", u.className());
            assertEquals("P1", u.providingPluginId());
            assertEquals("P1#0", u.id());
            assertEquals("v", u.attributes().get("k"));

            // snapshot immutable
            assertThrows(UnsupportedOperationException.class, () -> seen.get(0).add(u));

            v.startPlugin("P2");
            assertEquals(2, seen.size());
            assertEquals(2, seen.get(1).size());

            v.startPlugin("P3");
            assertEquals(2, seen.size()); // unrelated point
            assertEquals(1, otherCount.get());

            v.stopPlugin("P2");
            assertEquals(3, seen.size());
            assertEquals(1, seen.get(2).size());
            assertEquals("P1", seen.get(2).get(0).providingPluginId());

            // stopping unrelated plugin produces no callback for pt
            int before = seen.size();
            v.stopPlugin("P3");
            assertEquals(before, seen.size());

            assertTrue(reg.getUsagePointIds().contains("pt"));
            assertNotNull(reg.getUsages("pt"));
        } finally {
            props.clear();
            deleteTree(root);
        }
    }

    private static void writePlugin(Path dir, String json) throws IOException {
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("plugin.json"), json, StandardCharsets.UTF_8);
    }

    private static void deleteTree(Path root) throws IOException {
        if (root == null || !Files.exists(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) { } });
        }
    }
}
