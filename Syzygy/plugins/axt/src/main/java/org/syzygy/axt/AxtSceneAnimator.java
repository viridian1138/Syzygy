/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

/**
 * Deterministic server-generated animation for the ArtScene widgets.
 *
 * <p>Each frame is produced by calling AXT widget APIs (setPosition, setRotation,
 * setScale) into a GraphicsContext, exercising the widgets' JavaScript generation
 * rather than emitting raw animation JS. Button states and label selection remain
 * under server-side controller interaction (AxtControllerInteraction) so designation
 * is not overwritten by animation frames. Fresh widget instances with stable element
 * ids are used per frame so stateless HTTP requests remain deterministic.</p>
 */
public final class AxtSceneAnimator {

    public static final int LOOP_FRAMES = 60;

    private AxtSceneAnimator() {}

    public static double[] pose(int frameIndex) {
        int frame = Math.floorMod(frameIndex, LOOP_FRAMES);
        double angle = frame * 2.0 * Math.PI / LOOP_FRAMES;
        double x = round(Math.cos(angle) * 1.5);
        double y = round(1.4 + Math.sin(angle * 2.0) * 0.15);
        double z = round(-2.5 + Math.sin(angle) * 0.5);
        double rotY = round(angle);
        return new double[] { x, y, z, rotY };
    }

    public static String frameJs(int frameIndex) {
        int frame = Math.floorMod(frameIndex, LOOP_FRAMES);
        double[] pose = pose(frame);

        JsContext js = new JsContext();
        GraphicsContext gc = new GraphicsContext(js, "scene", AxtRoomBuilder.APP_CONTEXT);
        AxtRoomBuilder.ArtSceneWidgets widgets = AxtRoomBuilder.createWidgets();

        widgets.animatedCube.setPosition(new Vector3(pose[0], pose[1], pose[2]), gc);
        widgets.animatedCube.setRotation(new Vector3(0, pose[3], 0), gc);
        widgets.animatedCube.setScale(new Vector3(1, 1, 1), gc);

        gc.appendJs("scene.userData.animationFrame = " + frame + ";\n");
        return "// axt:animation-frame " + frame + "\n" + js.build();
    }

    public static String sequence(int startFrame, int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count must be >= 0");
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            out.append(frameJs(startFrame + i));
        }
        return out.toString();
    }

    private static double round(double value) {
        return Math.round(value * 1000000.0) / 1000000.0;
    }
}
