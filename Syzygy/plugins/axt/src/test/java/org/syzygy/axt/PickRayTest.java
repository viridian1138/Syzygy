/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import org.syzygy.axt.widget.PickRay;

public final class PickRayTest {
    private PickRayTest() {}

    private static final String SNAPSHOT = """
            const pickRay0 = new THREE.Group();
            pickRay0.userData.kind = "axt-pick-ray";
            pickRay0.userData.elementId = "pickRay0";
            pickRay0.userData.hand = "left";
            pickRay0.userData.length = 3;
            pickRay0.userData.designated = null;
            pickRay0.position.set(0, 0, 0);
            pickRay0.rotation.set(0, 0, 0);
            pickRay0.visible = false;
            {
              const rayGeometry = new THREE.BoxGeometry(0.012, 0.012, 3);
              const rayMaterial = new THREE.MeshBasicMaterial({ color: 0x00ffff });
              const rayMesh = new THREE.Mesh(rayGeometry, rayMaterial);
              rayMesh.position.set(0, 0, -1.5);
              pickRay0.add(rayMesh);
            }
            """;

    public static void testPickRaySnapshotAndDeterminism() {
        PickRay first = new PickRay("left");
        first.setElementId("pickRay0");
        assertEquals(SNAPSHOT, first.emit(new JsContext()));

        PickRay second = new PickRay("left");
        second.setElementId("pickRay0");
        assertEquals(SNAPSHOT, second.emit(new JsContext()));
    }

    public static void testPickRayIncrementalUpdateApis() {
        PickRay ray = new PickRay("left");
        ray.setElementId("pickRay0");
        GraphicsContext gc = new GraphicsContext(new JsContext(), "scene", "artScene");
        ray.setVisible(true, gc);
        ray.setPosition(new Vector3(0.2, 1.3, -0.4), gc);
        ray.setRotation(new Vector3(0, 0.75, 0), gc);
        ray.setLength(4.5, gc);
        ray.setDesignated("actionButton", gc);
        String js = gc.script();
        assertTrue(js.contains("tmpObj.artScene.pickRay0.visible = true;"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.position.set(0.2, 1.3, -0.4);"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.rotation.set(0, 0.75, 0);"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.scale.z = 1.5;"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.userData.length = 4.5;"), js);
        assertTrue(js.contains("tmpObj.artScene.pickRay0.userData.designated = \"actionButton\";"), js);
    }
}
