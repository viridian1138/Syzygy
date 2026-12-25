/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import java.util.List;

import org.syzygy.axt.widget.LabelWidget;
import org.syzygy.axt.widget.LayoutEngine;
import org.syzygy.axt.widget.LayoutMode;
import org.syzygy.axt.widget.PanelWidget;

public final class WidgetPrimitivesTest {
    private WidgetPrimitivesTest() {}

    public static void testColumnLayoutPositionsAndDeterministicJs() {
        PanelWidget panel = new PanelWidget();
        panel.layout(LayoutMode.COLUMN).spacing(0.2).padding(0, 0).itemSize(1.0, 0.5);
        panel.addChild(new LabelWidget("A"));
        panel.addChild(new LabelWidget("B"));

        List<LayoutEngine.LayoutResult> layout = LayoutEngine.layout(panel.children(), panel.layoutMode(), panel.spacing(), panel.paddingX(), panel.paddingY(), panel.itemWidth(), panel.itemHeight());
        assertEquals(2, layout.size());
        assertTrue(Math.abs(layout.get(0).position.getY() - 0.0) < 0.0001, "y0=" + layout.get(0).position.getY());
        assertTrue(Math.abs(layout.get(1).position.getY() - (-0.7)) < 0.0001, "y1=" + layout.get(1).position.getY());
        assertTrue(Math.abs((layout.get(0).position.getY() - layout.get(1).position.getY()) - (0.5 + 0.2)) < 0.0001, "spacing/height mismatch");

        JsContext js1 = new JsContext();
        String a = panel.emit(js1);
        JsContext js2 = new JsContext();
        PanelWidget panel2 = new PanelWidget();
        panel2.layout(LayoutMode.COLUMN).spacing(0.2).padding(0, 0).itemSize(1.0, 0.5);
        panel2.addChild(new LabelWidget("A"));
        panel2.addChild(new LabelWidget("B"));
        String b = panel2.emit(js2);
        assertEquals(a, b);
        assertTrue(a.contains("userData.text = \"A\""), a);
        assertTrue(a.contains("userData.text = \"B\""), a);
        assertTrue(a.contains("new THREE.Group()"), a);
        assertTrue(a.contains(".position.set(0, 0, 0);"), a);
        assertTrue(a.contains(".position.set(0, -0.7, 0);"), a);
    }

    public static void testNestedGroupWorldTransformMath() {
        double[] parent = Mat4.compose(new Vector3(1, 2, 3), new Vector3(1, 1, 1));
        double[] childLocal = Mat4.compose(new Vector3(4, 5, 6), new Vector3(1, 1, 1));
        double[] world = Mat4.multiply(parent, childLocal);
        Vector3 t = Mat4.translation(world);
        assertTrue(Math.abs(t.getX() - 5) < 0.0001, "x=" + t.getX());
        assertTrue(Math.abs(t.getY() - 7) < 0.0001, "y=" + t.getY());
        assertTrue(Math.abs(t.getZ() - 9) < 0.0001, "z=" + t.getZ());
    }

    public static void testIdenticalScenesProduceIdenticalJs() {
        AxtScene s1 = new AxtScene("room1");
        PanelWidget p1 = new PanelWidget();
        p1.layout(LayoutMode.COLUMN).itemSize(1, 0.5).spacing(0.2);
        p1.addChild(new LabelWidget("Hello"));
        s1.add(p1);

        AxtScene s2 = new AxtScene("room1");
        PanelWidget p2 = new PanelWidget();
        p2.layout(LayoutMode.COLUMN).itemSize(1, 0.5).spacing(0.2);
        p2.addChild(new LabelWidget("Hello"));
        s2.add(p2);

        assertEquals(s1.buildScript(), s2.buildScript());
    }
}
