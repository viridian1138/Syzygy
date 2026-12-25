/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import org.syzygy.axt.widget.SelectableText;
import org.syzygy.axt.widget.TextExpansionConfig;

public final class SelectableTextTest {
    private SelectableTextTest() {}

    private static void assertDouble(double expected, double actual) {
        assertTrue(Math.abs(expected - actual) < 0.000001, "expected " + expected + " but was " + actual);
    }

    public static void testConfigClampsFactorToMax() {
        TextExpansionConfig clamped = new TextExpansionConfig(5.0, 2.5);
        assertDouble(2.5, clamped.factor());
        assertDouble(2.5, clamped.max());
        assertDouble(2.5, clamped.clamp(4.0));

        TextExpansionConfig belowOne = new TextExpansionConfig(0.4, 3.0);
        assertDouble(1.0, belowOne.factor());

        TextExpansionConfig defaults = new TextExpansionConfig();
        assertDouble(TextExpansionConfig.DEFAULT_FACTOR, defaults.factor());
        assertDouble(TextExpansionConfig.DEFAULT_MAX, defaults.max());

        assertThrows(IllegalArgumentException.class, () -> new TextExpansionConfig(2.0, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new TextExpansionConfig(Double.NaN, 3.0));
    }

    public static void testSelectionExpandsScaleAndDeselectionReturnsToOne() {
        SelectableText text = new SelectableText("Read me", new TextExpansionConfig(2.5, 3.0));
        JsContext ctx = new JsContext();
        String initial = text.emit(ctx);
        assertTrue(initial.contains("selectableText_1.scale.set(1, 1, 1);"), initial);
        assertTrue(initial.contains("selectableText_1.userData.expansionFactor = 2.5;"), initial);
        assertTrue(initial.contains("selectableText_1.userData.setSelected"), initial);
        assertDouble(1.0, text.selectionScale());

        String selectedJs = text.select(ctx);
        assertTrue(selectedJs.contains("selectableText_1.scale.set(2.5, 2.5, 2.5);"), selectedJs);
        assertTrue(selectedJs.contains("AXT.postEvent(\"select\", \"selectableText_1\""), selectedJs);
        assertDouble(2.5, text.selectionScale());

        String deselectedJs = text.deselect(ctx);
        assertTrue(deselectedJs.contains("selectableText_1.scale.set(1, 1, 1);"), deselectedJs);
        assertTrue(deselectedJs.contains("AXT.postEvent(\"deselect\", \"selectableText_1\""), deselectedJs);
        assertDouble(1.0, text.selectionScale());
    }

    public static void testClampedFactorUsedInEmittedScale() {
        SelectableText text = new SelectableText("Large", new TextExpansionConfig(9.0, 2.0));
        JsContext ctx = new JsContext();
        String initial = text.emit(ctx);
        assertTrue(initial.contains("selectableText_1.userData.expansionFactor = 2;"), initial);
        assertTrue(text.select(ctx).contains("selectableText_1.scale.set(2, 2, 2);"));
    }

    public static void testDeterministicEmissionAcrossRuns() {
        SelectableText first = new SelectableText("Deterministic", new TextExpansionConfig(1.8, 3.0));
        SelectableText second = new SelectableText("Deterministic", new TextExpansionConfig(1.8, 3.0));
        assertEquals(first.emit(new JsContext()), second.emit(new JsContext()));
        assertEquals(first.select(new JsContext()), second.select(new JsContext()));
    }
}
