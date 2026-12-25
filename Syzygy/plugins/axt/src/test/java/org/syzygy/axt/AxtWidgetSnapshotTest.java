/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.AxtLabel;

public final class AxtWidgetSnapshotTest {
    private AxtWidgetSnapshotTest() {}

    private static final String LABEL_SNAPSHOT = """
            const axtLabel_1 = new THREE.Group();
            axtLabel_1.userData.kind = "axt-label";
            axtLabel_1.userData.elementId = "axtLabel_1";
            axtLabel_1.userData.text = "Hello";
            axtLabel_1.position.set(0, 0, 0);
            axtLabel_1.scale.set(1, 1, 1);
            {
              const canvas = document.createElement("canvas");
              canvas.width = 512;
              canvas.height = 128;
              const ctx2d = canvas.getContext("2d");
              ctx2d.clearRect(0, 0, canvas.width, canvas.height);
              ctx2d.font = "bold 48px sans-serif";
              ctx2d.textAlign = "center";
              ctx2d.textBaseline = "middle";
              ctx2d.fillStyle = "#ffffff";
              ctx2d.fillText("Hello", canvas.width / 2, canvas.height / 2);
              const texture = new THREE.CanvasTexture(canvas);
              texture.needsUpdate = true;
              const geometry = new THREE.PlaneGeometry(1, 0.25);
              const material = new THREE.MeshBasicMaterial({ map: texture, transparent: true, side: THREE.DoubleSide });
              const textMesh = new THREE.Mesh(geometry, material);
              axtLabel_1.add(textMesh);
            }
            """;

    private static final String BUTTON_SNAPSHOT = """
            const axtButton_1 = new THREE.Group();
            axtButton_1.userData.kind = "axt-button";
            axtButton_1.userData.elementId = "axtButton_1";
            axtButton_1.userData.text = "OK";
            axtButton_1.userData.states = ["idle", "hover", "select", "press"];
            axtButton_1.userData.stateColors = {
              idle: 0x335577,
              hover: 0x4488bb,
              select: 0x66aadd,
              press: 0x88ccff
            };
            axtButton_1.position.set(0, 0, 0);
            axtButton_1.scale.set(1, 1, 1);
            {
              const boxGeometry = new THREE.BoxGeometry(0.8, 0.25, 0.04);
              const boxMaterial = new THREE.MeshPhongMaterial({ color: 0x335577, side: THREE.DoubleSide });
              const boxMesh = new THREE.Mesh(boxGeometry, boxMaterial);
              axtButton_1.add(boxMesh);
              axtButton_1.userData.setState = function (state) {
                const color = axtButton_1.userData.stateColors[state];
                if (color !== undefined) { boxMaterial.color.setHex(color); }
                axtButton_1.userData.state = state;
              };
              {
                const canvas = document.createElement("canvas");
                canvas.width = 512;
                canvas.height = 128;
                const ctx2d = canvas.getContext("2d");
                ctx2d.clearRect(0, 0, canvas.width, canvas.height);
                ctx2d.font = "bold 48px sans-serif";
                ctx2d.textAlign = "center";
                ctx2d.textBaseline = "middle";
                ctx2d.fillStyle = "#ffffff";
                ctx2d.fillText("OK", canvas.width / 2, canvas.height / 2);
                const texture = new THREE.CanvasTexture(canvas);
                texture.needsUpdate = true;
                const geometry = new THREE.PlaneGeometry(0.72, 0.175);
                const material = new THREE.MeshBasicMaterial({ map: texture, transparent: true, side: THREE.DoubleSide });
                const buttonLabelMesh = new THREE.Mesh(geometry, material);
                buttonLabelMesh.position.z = 0.021;
                axtButton_1.add(buttonLabelMesh);
              }
            }
            axtButton_1.userData.state = "idle";
            axtButton_1.addEventListener("pointerover", function () {
              axtButton_1.userData.setState("hover");
              AXT.postEvent("hover", "axtButton_1", { state: "hover" });
            });
            axtButton_1.addEventListener("pointerout", function () {
              axtButton_1.userData.setState("idle");
              AXT.postEvent("idle", "axtButton_1", { state: "idle" });
            });
            axtButton_1.addEventListener("selectstart", function () {
              axtButton_1.userData.setState("press");
              AXT.postEvent("press", "axtButton_1", { state: "press" });
            });
            axtButton_1.addEventListener("selectend", function () {
              axtButton_1.userData.setState("select");
              AXT.postEvent("select", "axtButton_1", { state: "select" });
              AXT.postEvent("click", "axtButton_1", { state: "select" });
            });
            """;

    public static void testAxtLabelSnapshot() {
        assertEquals(LABEL_SNAPSHOT, new AxtLabel("Hello").emit(new JsContext()));
    }

    public static void testAxtButtonSnapshot() {
        assertEquals(BUTTON_SNAPSHOT, new AxtButton("OK").emit(new JsContext()));
    }

    public static void testDeterministicEmissionAcrossRuns() {
        assertEquals(LABEL_SNAPSHOT, new AxtLabel("Hello").emit(new JsContext()));
        assertEquals(BUTTON_SNAPSHOT, new AxtButton("OK").emit(new JsContext()));
        assertEquals(LABEL_SNAPSHOT, new AxtLabel("Hello").emit(new JsContext()));
    }

    public static void testWidgetsAssembleIntoScene() {
        AxtScene scene = new AxtScene("room1");
        scene.add(new AxtLabel("Hello"));
        scene.add(new AxtButton("OK"));
        String script = scene.buildScript();
        assertTrue(script.contains("scene.add(axtLabel_1);"), script);
        assertTrue(script.contains("scene.add(axtButton_2);"), script);
        assertTrue(script.contains("AXT.postEvent(\"click\""), script);
        assertTrue(script.contains("AXT.postEvent(\"hover\""), script);
    }

    public static void testRuntimeDefinesEventEndpoint() {
        String runtime = new AxtServiceImpl().getRuntimeScript();
        assertTrue(runtime.contains("EVENT_PATH: \"/axt/event\""), runtime);
        assertTrue(runtime.contains("postEvent(type, target, payload)"), runtime);
        assertTrue(runtime.contains("fetch(AXT.EVENT_PATH"), runtime);
    }
}
