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

package org.syzygy.core.json;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.util.List;
import java.util.Map;

/**
 * Tests for the hand-written JSON parser.
 */
public final class JsonTest {

    private JsonTest() {
        // static test methods only
    }

    public static void testParsesObjectWithTypes() {
        Object value = Json.parse("{\"s\":\"hi\",\"i\":42,\"d\":3.5,\"b\":true,\"n\":null,\"a\":[1,false]}");
        Map<?, ?> map = (Map<?, ?>) value;
        assertEquals("hi", map.get("s"));
        assertEquals(Integer.valueOf(42), map.get("i"));
        assertEquals(Double.valueOf(3.5), map.get("d"));
        assertEquals(Boolean.TRUE, map.get("b"));
        assertTrue(map.containsKey("n"));
        assertNull(map.get("n"));
        List<?> arr = (List<?>) map.get("a");
        assertEquals(2, arr.size());
        assertEquals(Integer.valueOf(1), arr.get(0));
        assertEquals(Boolean.FALSE, arr.get(1));
    }

    public static void testParsesEscapesAndUnicode() {
        Object value = Json.parse("{\"t\":\"line\\n\\t\\\"\\\\\\/\\u0041\"}");
        Map<?, ?> map = (Map<?, ?>) value;
        assertEquals("line\n\t\"\\/" + "A", map.get("t"));
    }

    public static void testHandlesWhitespaceAndNesting() {
        Object value = Json.parse(" \n\t { \"o\" : { \"k\" : [ {\"x\":1} , 2 ] } } \n ");
        Map<?, ?> root = (Map<?, ?>) value;
        Map<?, ?> o = (Map<?, ?>) root.get("o");
        List<?> k = (List<?>) o.get("k");
        Map<?, ?> inner = (Map<?, ?>) k.get(0);
        assertEquals(Integer.valueOf(1), inner.get("x"));
        assertEquals(Integer.valueOf(2), k.get(1));
    }

    public static void testRejectsTrailingGarbage() {
        JsonException e = assertThrows(JsonException.class, () -> Json.parse("{\"a\":1} trailing"));
        assertTrue(e.getMessage().contains("Trailing garbage"), e.getMessage());
    }

    public static void testRejectsMalformedJson() {
        assertThrows(JsonException.class, () -> Json.parse("{\"a\":}"));
        assertThrows(JsonException.class, () -> Json.parse("{a:1}"));
        assertThrows(JsonException.class, () -> Json.parse("[1,]"));
        assertThrows(JsonException.class, () -> Json.parse("\"unterminated"));
    }
}
