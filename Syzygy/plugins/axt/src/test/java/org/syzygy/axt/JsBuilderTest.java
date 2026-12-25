/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertThrows;

public final class JsBuilderTest {
    private JsBuilderTest() {}

    public static void testStringEscaping() {
        assertEquals("\"hi\"", JsBuilder.string("hi"));
        assertEquals("\"a\\\"b\\\\c\"", JsBuilder.string("a\"b\\c"));
        assertEquals("\"line\\nnext\\r\\t\"", JsBuilder.string("line\nnext\r\t"));
        assertEquals("null", JsBuilder.string(null));
    }

    public static void testNumericFormattingLocaleIndependent() {
        assertEquals("1.5", JsBuilder.number(1.5));
        assertEquals("42", JsBuilder.number(42.0));
        assertEquals("-0.125", JsBuilder.number(-0.125));
        assertThrows(IllegalArgumentException.class, () -> JsBuilder.number(Double.NaN));
    }

    public static void testIdentifierValidation() {
        assertEquals("THREE", JsBuilder.identifier("THREE"));
        assertEquals("_ok$", JsBuilder.identifier("_ok$"));
        assertThrows(IllegalArgumentException.class, () -> JsBuilder.identifier("9bad"));
        assertThrows(IllegalArgumentException.class, () -> JsBuilder.identifier("bad-name"));
    }
}
