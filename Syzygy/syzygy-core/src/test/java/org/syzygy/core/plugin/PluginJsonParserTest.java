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

package org.syzygy.core.plugin;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.syzygy.core.json.JsonException;
import org.syzygy.core.json.PluginJsonParser;

/**
 * Tests for plugin descriptor parsing.
 */
public final class PluginJsonParserTest {

    private PluginJsonParserTest() {
        // static test methods only
    }

    public static void testParsesValidFixture() throws Exception {
        PluginDescriptor d = PluginJsonParser.parse(resource("plugin-valid.json"));
        assertEquals("org.example.plugin", d.id());
        assertEquals("Example", d.name());
        assertEquals("1.0.0", d.version());
        assertEquals("org.example.Activator", d.activator());
        assertTrue(d.autoStart());

        assertEquals(2, d.requires().size());
        assertEquals("syzygy.core", d.requires().get(0).id());
        assertNotNull(d.requires().get(0).versionRange());
        assertTrue(d.requires().get(0).versionRange().contains("1.0.0"));
        assertFalse(d.requires().get(0).versionRange().contains("2.0.0"));
        assertEquals("syzygy.optional", d.requires().get(1).id());
        assertNull(d.requires().get(1).versionRange());

        assertEquals(1, d.usagePoints().size());
        assertEquals("org.example.point", d.usagePoints().get(0).id());
        assertEquals("Example Point", d.usagePoints().get(0).name());

        assertEquals(1, d.usages().size());
        UsageContribution c = d.usages().get(0);
        assertEquals("org.example.point", c.usagePoint());
        assertEquals("org.example.Impl", c.className());
        assertEquals("value", c.attributes().get("key"));
        assertEquals("2", c.attributes().get("count"));
        assertEquals("true", c.attributes().get("enabled"));
    }

    public static void testParsesMinimalFixture() throws Exception {
        PluginDescriptor d = PluginJsonParser.parse(resource("plugin-minimal.json"));
        assertEquals("org.example.minimal", d.id());
        assertEquals("0.1", d.version());
        assertNull(d.name());
        assertNull(d.activator());
        assertFalse(d.autoStart());
        assertTrue(d.requires().isEmpty());
        assertTrue(d.usagePoints().isEmpty());
        assertTrue(d.usages().isEmpty());
    }

    public static void testMissingIdThrowsDescriptive() throws Exception {
        String json = resource("plugin-bad-missing-id.json");
        JsonException e = assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
        assertTrue(e.getMessage().contains("id"), e.getMessage());
    }

    public static void testDuplicateUsagePointThrows() throws Exception {
        String json = resource("plugin-bad-duplicate-point.json");
        JsonException e = assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
        assertTrue(e.getMessage().contains("Duplicate usage point id"), e.getMessage());
    }

    public static void testTrailingGarbageThrows() throws Exception {
        String json = resource("plugin-bad-trailing.json");
        JsonException e = assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
        assertTrue(e.getMessage().contains("Trailing garbage"), e.getMessage());
    }

    public static void testInvalidVersionRangeThrowsDescriptive() {
        String json = "{"
                + "\"id\":\"org.example.bad\","
                + "\"version\":\"1.0.0\","
                + "\"requires\":[{\"id\":\"dep\",\"version\":\"not-a-range\"}]"
                + "}";
        JsonException e = assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
        assertTrue(e.getMessage().contains("Invalid version range"), e.getMessage());
        assertTrue(e.getMessage().contains("dep"), e.getMessage());
    }

    public static void testInvalidPluginVersionThrows() {
        String json = "{\"id\":\"org.example.bad\",\"version\":\"\"}";
        assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
    }

    public static void testRejectsJvmVersionLockField() {
        String json = "{"
                + "\"id\":\"org.example.bad\","
                + "\"version\":\"1.0.0\","
                + "\"jvmVersion\":\"17\""
                + "}";
        JsonException e = assertThrows(JsonException.class, () -> PluginJsonParser.parse(json));
        assertTrue(e.getMessage().contains("Unknown field"), e.getMessage());
        assertTrue(e.getMessage().contains("jvmVersion"), e.getMessage());
    }

    public static void testUsagePointDescriptionAccepted() throws Exception {
        String json = "{\"id\":\"a\",\"version\":\"1.0.0\",\"usagePoints\":[{\"id\":\"p\",\"description\":\"d\"}]}";
        PluginDescriptor d = PluginJsonParser.parse(json);
        assertEquals("d", d.usagePoints().get(0).description());
    }

    private static String resource(String name) throws IOException {
        try (InputStream in = PluginJsonParserTest.class.getResourceAsStream("/" + name)) {
            if (in == null) {
                throw new IOException("Missing test resource: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
