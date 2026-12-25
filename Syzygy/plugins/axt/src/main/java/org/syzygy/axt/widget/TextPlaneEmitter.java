/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import org.syzygy.axt.JsBuilder;

/**
 * Emits deterministic canvas-based text plane JS using THREE.js primitives only.
 */
final class TextPlaneEmitter {

    private TextPlaneEmitter() {}

    static String emit(String parentVar, String meshVar, String text,
                       double width, double height, int fontSize, String color, double z, String indent) {
        String p = indent == null ? "" : indent;
        JsBuilder js = new JsBuilder();
        js.line(p + "{");
        js.line(p + "  const canvas = document.createElement(\"canvas\");");
        js.line(p + "  canvas.width = 512;");
        js.line(p + "  canvas.height = 128;");
        js.line(p + "  const ctx2d = canvas.getContext(\"2d\");");
        js.line(p + "  ctx2d.clearRect(0, 0, canvas.width, canvas.height);");
        js.line(p + "  ctx2d.font = \"bold " + fontSize + "px sans-serif\";");
        js.line(p + "  ctx2d.textAlign = \"center\";");
        js.line(p + "  ctx2d.textBaseline = \"middle\";");
        js.line(p + "  ctx2d.fillStyle = " + JsBuilder.string(color) + ";");
        js.line(p + "  ctx2d.fillText(" + JsBuilder.string(text) + ", canvas.width / 2, canvas.height / 2);");
        js.line(p + "  const texture = new THREE.CanvasTexture(canvas);");
        js.line(p + "  texture.needsUpdate = true;");
        js.line(p + "  const geometry = new THREE.PlaneGeometry("
                + JsBuilder.number(width) + ", " + JsBuilder.number(height) + ");");
        js.line(p + "  const material = new THREE.MeshBasicMaterial({ map: texture, transparent: true, side: THREE.DoubleSide });");
        js.line(p + "  const " + JsBuilder.identifier(meshVar) + " = new THREE.Mesh(geometry, material);");
        if (z != 0.0) {
            js.line(p + "  " + JsBuilder.identifier(meshVar) + ".position.z = " + JsBuilder.number(z) + ";");
        }
        js.line(p + "  " + JsBuilder.identifier(parentVar) + ".add(" + JsBuilder.identifier(meshVar) + ");");
        js.line(p + "}");
        return js.build();
    }
}
