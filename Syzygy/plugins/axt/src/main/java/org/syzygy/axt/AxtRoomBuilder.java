/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Objects;

import org.syzygy.axt.controller.AxtControllerRig;
import org.syzygy.axt.widget.AxtButton;
import org.syzygy.axt.widget.SelectableText;
import org.syzygy.axt.widget.TextExpansionConfig;

/**
 * Builds deterministic server-side scene JS for a WebXR room ("ArtScene").
 *
 * <p>Floor is always present; walls and central desk are optional per RoomConfig.
 * All interactive/animated elements are AXT widgets with stable element ids so
 * AxtSceneAnimator can update them via widget APIs on each frame.</p>
 */
public final class AxtRoomBuilder {

    public static final String APP_CONTEXT = "artScene";
    public static final String MARKER_FLOOR = "room:floor";
    public static final String MARKER_WALLS = "room:walls";
    public static final String MARKER_DESK = "room:desk";
    public static final String MARKER_ANIMATION = "room:animation";
    public static final String ANIMATED_WIDGET_ID = "animatedCube";
    public static final String ACTION_BUTTON_ID = "actionButton";
    public static final String SELECTABLE_TEXT_ID = "selectableText";
    public static final String ANIMATED_WIDGET_TARGET =
            "tmpObj." + APP_CONTEXT + "." + ANIMATED_WIDGET_ID;

    public static final class ArtSceneWidgets {
        public final AxtButton animatedCube;
        public final AxtButton actionButton;
        public final SelectableText selectableText;

        private ArtSceneWidgets(AxtButton animatedCube, AxtButton actionButton,
                                SelectableText selectableText) {
            this.animatedCube = animatedCube;
            this.actionButton = actionButton;
            this.selectableText = selectableText;
        }
    }

    public static ArtSceneWidgets createWidgets() {
        AxtButton animatedCube = new AxtButton("Animated Cube");
        animatedCube.setElementId(ANIMATED_WIDGET_ID);
        animatedCube.setPosition(new Vector3(1.5, 1.4, -2.5));

        AxtButton actionButton = new AxtButton("Click");
        actionButton.setElementId(ACTION_BUTTON_ID);
        actionButton.setPosition(new Vector3(-0.6, 1.4, -2));

        SelectableText selectableText = new SelectableText(
                "Select text to expand", new TextExpansionConfig(2.0, 3.0));
        selectableText.setElementId(SELECTABLE_TEXT_ID);
        selectableText.setPosition(new Vector3(0.6, 1.4, -2));

        return new ArtSceneWidgets(animatedCube, actionButton, selectableText);
    }

    public String build(RoomConfig config) {
        Objects.requireNonNull(config, "config");
        AxtScene scene = new AxtScene(APP_CONTEXT);
        JsContext js = new JsContext();
        GraphicsContext gc = scene.begin(js);
        emitLights(gc);
        emitFloor(gc);
        if (config.walls()) {
            emitWalls(gc);
        }
        if (config.desk()) {
            emitDesk(gc);
        }
        emitWidgets(gc);
        js.line("  camera.position.set(0, 1.6, 3);");
        js.line("  scene.userData.animationFrame = 0;");
        scene.end(js);
        return js.build();
    }

    public String buildDefaultScene() {
        return build(RoomConfig.DEFAULT);
    }

    public static void emitLights(GraphicsContext gc) {
        gc.appendJs("  {\n");
        gc.appendJs("    const hemi = new THREE.HemisphereLight(0xddeeff, 0x223344, 1.2);\n");
        gc.appendJs("    scene.add(hemi);\n");
        gc.appendJs("    const key = new THREE.DirectionalLight(0xffffff, 0.8);\n");
        gc.appendJs("    key.position.set(2, 4, 3);\n");
        gc.appendJs("    scene.add(key);\n");
        gc.appendJs("  }\n");
    }

    public static void emitFloor(GraphicsContext gc) {
        gc.appendJs("  // " + MARKER_FLOOR + "\n");
        gc.appendJs("  {\n");
        gc.appendJs("    const floor = new THREE.Mesh(new THREE.PlaneGeometry(10, 10),\n");
        gc.appendJs("        new THREE.MeshPhongMaterial({ color: 0x223344, side: THREE.DoubleSide }));\n");
        gc.appendJs("    floor.rotation.x = -Math.PI / 2;\n");
        gc.appendJs("    floor.userData.kind = \"room-floor\";\n");
        gc.appendJs("    scene.add(floor);\n");
        gc.appendJs("    tmpObj." + gc.getApplicationContext() + ".roomFloor = floor;\n");
        gc.appendJs("  }\n");
    }

    private static void emitWalls(GraphicsContext gc) {
        gc.appendJs("  // " + MARKER_WALLS + "\n");
        gc.appendJs("  {\n");
        gc.appendJs("    const wallMaterial = new THREE.MeshPhongMaterial({ color: 0x334455, side: THREE.DoubleSide });\n");
        emitWall(gc, "roomWallNorth", 0, 1.5, -5, 10, 3, 0.1);
        emitWall(gc, "roomWallSouth", 0, 1.5, 5, 10, 3, 0.1);
        emitWall(gc, "roomWallWest", -5, 1.5, 0, 0.1, 3, 10);
        emitWall(gc, "roomWallEast", 5, 1.5, 0, 0.1, 3, 10);
        gc.appendJs("  }\n");
    }

    private static void emitWall(GraphicsContext gc, String var,
                                 double x, double y, double z, double w, double h, double d) {
        gc.appendJs("    const " + var + " = new THREE.Mesh(new THREE.BoxGeometry("
                + JsBuilder.number(w) + ", " + JsBuilder.number(h) + ", " + JsBuilder.number(d) + "), wallMaterial);\n");
        gc.appendJs("    " + var + ".position.set(" + JsBuilder.number(x) + ", "
                + JsBuilder.number(y) + ", " + JsBuilder.number(z) + ");\n");
        gc.appendJs("    " + var + ".userData.kind = \"room-wall\";\n");
        gc.appendJs("    scene.add(" + var + ");\n");
        gc.appendJs("    tmpObj." + APP_CONTEXT + "." + var + " = " + var + ";\n");
    }

    private static void emitDesk(GraphicsContext gc) {
        gc.appendJs("  // " + MARKER_DESK + "\n");
        gc.appendJs("  {\n");
        gc.appendJs("    const desk = new THREE.Group();\n");
        gc.appendJs("    desk.position.set(0, 0, -2.5);\n");
        gc.appendJs("    const deskMaterial = new THREE.MeshPhongMaterial({ color: 0x8b5a2b });\n");
        gc.appendJs("    const top = new THREE.Mesh(new THREE.BoxGeometry(2, 0.08, 1), deskMaterial);\n");
        gc.appendJs("    top.position.y = 0.75;\n");
        gc.appendJs("    desk.add(top);\n");
        emitDeskLeg(gc, "legNW", -0.9, -0.4);
        emitDeskLeg(gc, "legNE", 0.9, -0.4);
        emitDeskLeg(gc, "legSW", -0.9, 0.4);
        emitDeskLeg(gc, "legSE", 0.9, 0.4);
        gc.appendJs("    desk.userData.kind = \"room-desk\";\n");
        gc.appendJs("    scene.add(desk);\n");
        gc.appendJs("    tmpObj." + APP_CONTEXT + ".roomDesk = desk;\n");
        gc.appendJs("  }\n");
    }

    private static void emitDeskLeg(GraphicsContext gc, String var, double x, double z) {
        gc.appendJs("    const " + var + " = new THREE.Mesh(new THREE.BoxGeometry(0.08, 0.75, 0.08), deskMaterial);\n");
        gc.appendJs("    " + var + ".position.set(" + JsBuilder.number(x) + ", 0.375, " + JsBuilder.number(z) + ");\n");
        gc.appendJs("    desk.add(" + var + ");\n");
    }

    private static void emitWidgets(GraphicsContext gc) {
        gc.appendJs("  // " + MARKER_ANIMATION + "\n");
        ArtSceneWidgets widgets = createWidgets();
        widgets.animatedCube.emitInto(gc);
        widgets.animatedCube.addToScene(gc);
        widgets.actionButton.emitInto(gc);
        widgets.actionButton.addToScene(gc);
        widgets.selectableText.emitInto(gc);
        widgets.selectableText.addToScene(gc);
        for (AxtControllerRig rig : AxtControllerRig.createAll()) {
            rig.visual.emitInto(gc);
            rig.visual.addToScene(gc);
            rig.pickRay.emitInto(gc);
            rig.pickRay.addToScene(gc);
        }
    }
}
