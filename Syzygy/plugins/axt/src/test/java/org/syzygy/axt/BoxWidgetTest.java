/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import org.syzygy.axt.material.MeshPhongMaterial;
import org.syzygy.axt.material.MeshPhongMaterialInitializer;
import org.syzygy.axt.widget.BoxWidget;
import org.syzygy.axt.widget.BoxWidgetInitializer;

public final class BoxWidgetTest {
    private BoxWidgetTest() {}

    public static void testCreateAddAndAnimatePosition() {
        JsContext js = new JsContext();
        GraphicsContext gc = new GraphicsContext(js, "scene", "app1");

        BoxWidgetInitializer init = new BoxWidgetInitializer();
        init.setLength(new Vector3(1, 2, 3));
        init.setPosition(new Vector3(0, 1, -6.5));
        init.setMaterial(MeshPhongMaterial.create(gc, new MeshPhongMaterialInitializer("0xff2222")));

        BoxWidget box = BoxWidget.create(gc, init);
        box.addToScene(gc);
        box.setPosition(new Vector3(0.5, 1.25, -6.5), gc); // server-side animation/update

        String out = js.build();
        assertTrue(out.contains("new THREE.BoxGeometry(1, 2, 3)"), out);
        assertTrue(out.contains("new THREE.MeshPhongMaterial"), out);
        assertTrue(out.contains(".position.set(0, 1, -6.5)"), out);
        assertTrue(out.contains("scene.add(" + box.meshContext() + ")"), out);
        assertTrue(out.contains(box.meshContext() + ".position.set(0.5, 1.25, -6.5)"), out);
        assertTrue(Math.abs(0.5 - box.getPosition().getX()) < 0.000001, "x=" + box.getPosition().getX());
    }

    public static void testRemoveAndDisposeEmitJs() {
        JsContext js = new JsContext();
        GraphicsContext gc = new GraphicsContext(js, "scene", "app1");
        BoxWidget box = BoxWidget.create(gc, new BoxWidgetInitializer());
        box.removeFromScene(gc);
        box.dispose(gc);
        String out = js.build();
        assertTrue(out.contains("scene.remove(" + box.meshContext() + ")"), out);
        assertTrue(out.contains(".geometry.dispose()"), out);
        assertTrue(out.contains(box.geometryContext() + " = undefined;"), out);
    }
}
