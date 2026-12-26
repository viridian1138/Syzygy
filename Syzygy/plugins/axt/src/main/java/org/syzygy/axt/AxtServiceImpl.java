/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import org.syzygy.core.axt.AxtService;

public final class AxtServiceImpl implements AxtService {

    public static final String THREE_PATH = "/axt/three.module.js";
    public static final String RUNTIME_PATH = "/axt/axt-runtime.js";
    public static final String EVENT_PATH = "/axt/event";
    public static final String SCENE_PATH = "/axt/scene";
    public static final String ANIMATION_PATH = "/axt/animation";
    public static final String PAGE_PATH = "/axt/index.html";
    public static final String WEBXR_UNAVAILABLE = "WebXR not available";

    private final JsModuleImport threeImport = new JsModuleImport(THREE_PATH, "THREE");

    @Override
    public String getThreeModulePath() {
        return THREE_PATH;
    }

    @Override
    public String getRuntimePath() {
        return RUNTIME_PATH;
    }

    public JsModuleImport getThreeImport() {
        return threeImport;
    }

    public String getRuntimeScript() {
        JsBuilder js = new JsBuilder();
        js.line(threeImport.toImportLine());
        js.line("");
        js.line("const AXT = {");
        js.line("  THREE,");
        js.line("  version: \"0.1.0\",");
        js.line("  EVENT_PATH: " + JsBuilder.string(EVENT_PATH) + ",");
        js.line("  ANIMATION_PATH: " + JsBuilder.string(ANIMATION_PATH) + ",");
        js.line("  WEBXR_UNAVAILABLE_MESSAGE: " + JsBuilder.string(WEBXR_UNAVAILABLE) + ",");
        js.line("  createScene() {");
        js.line("    const scene = new THREE.Scene();");
        js.line("    const camera = new THREE.PerspectiveCamera(75, 1, 0.1, 1000);");
        js.line("    camera.name = \"camera\";");
        js.line("    scene.add(camera);");
        js.line("    return { scene, camera, THREE };");
        js.line("  },");
        js.line("  postEvent(type, target, payload) {");
        js.line("    try {");
        js.line("      return fetch(AXT.EVENT_PATH, {");
        js.line("        method: \"POST\",");
        js.line("        headers: { \"Content-Type\": \"application/json\" },");
        js.line("        body: JSON.stringify({ type: type, target: target, payload: payload || {} })");
        js.line("      }).catch(function () {});");
        js.line("    } catch (e) {");
        js.line("      return null;");
        js.line("    }");
        js.line("  },");
        js.line("  postEventTo(path, type, target, payload) {");
        js.line("    try {");
        js.line("      return fetch(path || AXT.EVENT_PATH, {");
        js.line("        method: \"POST\",");
        js.line("        headers: { \"Content-Type\": \"application/json\" },");
        js.line("        body: JSON.stringify({ type: type, target: target, payload: payload || {} })");
        js.line("      }).catch(function () {});");
        js.line("    } catch (e) {");
        js.line("      return null;");
        js.line("    }");
        js.line("  },");
        js.line("  createRenderer(canvas) {");
        js.line("    const renderer = new THREE.WebGLRenderer({ canvas: canvas || undefined, antialias: true });");
        js.line("    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));");
        js.line("    renderer.setSize(window.innerWidth, window.innerHeight);");
        js.line("    renderer.xr.enabled = true;");
        js.line("    renderer.xr.setReferenceSpaceType(\"local-floor\");");
        js.line("    if (!canvas) { document.body.appendChild(renderer.domElement); }");
        js.line("    return renderer;");
        js.line("  },");
        js.line("  async isImmersiveVrSupported() {");
        js.line("    if (typeof navigator === \"undefined\" || !navigator.xr ||");
        js.line("        typeof navigator.xr.isSessionSupported !== \"function\") {");
        js.line("      return false;");
        js.line("    }");
        js.line("    try {");
        js.line("      return await navigator.xr.isSessionSupported(\"immersive-vr\");");
        js.line("    } catch (e) {");
        js.line("      return false;");
        js.line("    }");
        js.line("  },");
        js.line("  async startImmersiveVr(renderer, optionalFeatures) {");
        js.line("    if (typeof navigator === \"undefined\" || !navigator.xr ||");
        js.line("        typeof navigator.xr.requestSession !== \"function\") {");
        js.line("      throw new Error(AXT.WEBXR_UNAVAILABLE_MESSAGE);");
        js.line("    }");
        js.line("    const features = optionalFeatures || [\"local-floor\", \"bounded-floor\", \"hand-tracking\"];");
        js.line("    const session = await navigator.xr.requestSession(\"immersive-vr\", {");
        js.line("      optionalFeatures: features");
        js.line("    });");
        js.line("    renderer.xr.setSession(session);");
        js.line("    return session;");
        js.line("  },");
        js.line("  wireControllers(scene, renderer) {");
        js.line("    const raycaster = new THREE.Raycaster();");
        js.line("    const tempMatrix = new THREE.Matrix4();");
        js.line("    const controllers = [];");
        js.line("    const designatedByController = [null, null];");
        js.line("    function designate(controller) {");
        js.line("      tempMatrix.identity().extractRotation(controller.matrixWorld);");
        js.line("      raycaster.ray.origin.setFromMatrixPosition(controller.matrixWorld);");
        js.line("      raycaster.ray.direction.set(0, 0, -1).applyMatrix4(tempMatrix);");
        js.line("      const hits = raycaster.intersectObjects(scene.children, true);");
        js.line("      for (let i = 0; i < hits.length; i++) {");
        js.line("        let node = hits[i].object;");
        js.line("        while (node && node !== scene) {");
        js.line("          if (node.userData && (node.userData.kind === \"axt-button\" ||");
        js.line("              node.userData.kind === \"axt-selectable-text\" ||");
        js.line("              node.userData.kind === \"axt-label\")) {");
        js.line("            return node.userData.elementId || node.name || node.id;");
        js.line("          }");
        js.line("          node = node.parent;");
        js.line("        }");
        js.line("      }");
        js.line("      return null;");
        js.line("    }");
        js.line("    function pose(controller) {");
        js.line("      const p = new THREE.Vector3();");
        js.line("      const q = new THREE.Quaternion();");
        js.line("      const e = new THREE.Euler();");
        js.line("      p.setFromMatrixPosition(controller.matrixWorld);");
        js.line("      tempMatrix.identity().extractRotation(controller.matrixWorld);");
        js.line("      q.setFromRotationMatrix(tempMatrix);");
        js.line("      e.setFromQuaternion(q, \"XYZ\");");
        js.line("      return { position: [p.x, p.y, p.z], rotation: [e.x, e.y, e.z] };");
        js.line("    }");
        js.line("    for (let i = 0; i < 2; i++) {");
        js.line("      const controller = renderer.xr.getController(i);");
        js.line("      const hand = i === 0 ? \"left\" : \"right\";");
        js.line("      controller.userData.connected = false;");
        js.line("      controller.addEventListener(\"connected\", function () {");
        js.line("        controller.userData.connected = true;");
        js.line("        AXT.postEvent(\"controller-connect\", \"controller-\" + i, { hand: hand, index: i });");
        js.line("      });");
        js.line("      controller.addEventListener(\"disconnected\", function () {");
        js.line("        controller.userData.connected = false;");
        js.line("        AXT.postEvent(\"controller-disconnect\", \"controller-\" + i, { hand: hand, index: i });");
        js.line("      });");
        js.line("      controller.addEventListener(\"selectstart\", function () {");
        js.line("        const target = designate(controller);");
        js.line("        designatedByController[i] = target;");
        js.line("        const pt = pose(controller);");
        js.line("        AXT.postEvent(\"trigger-down\", \"controller-\" + i, {");
        js.line("          hand: hand, index: i, position: pt.position, rotation: pt.rotation, designated: target");
        js.line("        });");
        js.line("      });");
        js.line("      controller.addEventListener(\"selectend\", function () {");
        js.line("        const target = designatedByController[i] || designate(controller);");
        js.line("        const pt = pose(controller);");
        js.line("        AXT.postEvent(\"trigger-up\", \"controller-\" + i, {");
        js.line("          hand: hand, index: i, position: pt.position, rotation: pt.rotation, designated: target");
        js.line("        });");
        js.line("      });");
        js.line("      scene.add(controller);");
        js.line("      controllers.push(controller);");
        js.line("    }");
        js.line("    return {");
        js.line("      raycaster: raycaster,");
        js.line("      controllers: controllers,");
        js.line("      poll(frame) {");
        js.line("        const f = frame || 0;");
        js.line("        for (let i = 0; i < controllers.length; i++) {");
        js.line("          const controller = controllers[i];");
        js.line("          if (!controller.userData.connected) { continue; }");
        js.line("          const target = designate(controller);");
        js.line("          const changed = target !== designatedByController[i];");
        js.line("          designatedByController[i] = target;");
        js.line("          if (changed || (f % 6 === 0)) {");
        js.line("            const pt = pose(controller);");
        js.line("            AXT.postEvent(\"controller-move\", \"controller-\" + i, {");
        js.line("              hand: i === 0 ? \"left\" : \"right\", index: i,");
        js.line("              position: pt.position, rotation: pt.rotation, designated: target");
        js.line("            });");
        js.line("          }");
        js.line("        }");
        js.line("      }");
        js.line("    };");
        js.line("  },");
        js.line("  attachResize(renderer, camera) {");
        js.line("    function onResize() {");
        js.line("      camera.aspect = window.innerWidth / Math.max(1, window.innerHeight);");
        js.line("      camera.updateProjectionMatrix();");
        js.line("      renderer.setSize(window.innerWidth, window.innerHeight);");
        js.line("    }");
        js.line("    window.addEventListener(\"resize\", onResize);");
        js.line("    return onResize;");
        js.line("  },");
        js.line("  showOverlay(message, blocking) {");
        js.line("    let overlay = document.getElementById(\"axt-overlay\");");
        js.line("    if (!overlay) {");
        js.line("      overlay = document.createElement(\"div\");");
        js.line("      overlay.id = \"axt-overlay\";");
        js.line("      document.body.appendChild(overlay);");
        js.line("    }");
        js.line("    overlay.textContent = message;");
        js.line("    overlay.style.display = \"block\";");
        js.line("    if (blocking) {");
        js.line("      overlay.style.cssText = \"position:fixed;inset:0;display:flex;align-items:center;justify-content:center;background:rgba(8,12,20,0.9);color:#fff;font:18px sans-serif;text-align:center;padding:24px;z-index:20;\";");
        js.line("    } else {");
        js.line("      overlay.style.cssText = \"position:fixed;top:0;left:0;right:0;background:rgba(8,12,20,0.85);color:#fff;font:16px sans-serif;text-align:center;padding:12px;z-index:10;pointer-events:none;\";");
        js.line("    }");
        js.line("    return overlay;");
        js.line("  },");
        js.line("  hideOverlay() {");
        js.line("    const overlay = document.getElementById(\"axt-overlay\");");
        js.line("    if (overlay) { overlay.style.display = \"none\"; }");
        js.line("  },");
        js.line("  applyUpdateScript(script, ctx) {");
        js.line("    const fn = new Function(\"THREE\", \"AXT\", \"scene\", \"camera\", \"tmpObj\", script);");
        js.line("    fn(THREE, AXT, ctx.scene, ctx.camera, globalThis.tmpObj || {});");
        js.line("  },");
        js.line("  async boot(createSceneFn, options) {");
        js.line("    const opts = options || {};");
        js.line("    const ctx = createSceneFn();");
        js.line("    const renderer = AXT.createRenderer(document.getElementById(\"axt-canvas\"));");
        js.line("    ctx.renderer = renderer;");
        js.line("    AXT.attachResize(renderer, ctx.camera);");
        js.line("    const controllerRig = AXT.wireControllers(ctx.scene, renderer);");
        js.line("    let frame = 0;");
        js.line("    renderer.setAnimationLoop(function (time) {");
        js.line("      controllerRig.poll(frame);");
        js.line("      if (typeof opts.onFrame === \"function\") { opts.onFrame(frame++, time, ctx); }");
        js.line("      renderer.render(ctx.scene, ctx.camera);");
        js.line("    });");
        js.line("    const supported = await AXT.isImmersiveVrSupported();");
        js.line("    const button = document.getElementById(\"axt-enter-vr\");");
        js.line("    if (button) {");
        js.line("      button.disabled = !supported;");
        js.line("      button.addEventListener(\"click\", async function () {");
        js.line("        try {");
        js.line("          await AXT.startImmersiveVr(renderer, opts.optionalFeatures);");
        js.line("          AXT.hideOverlay();");
        js.line("        } catch (e) {");
        js.line("          AXT.showOverlay(AXT.WEBXR_UNAVAILABLE_MESSAGE + \": \" + e.message, true);");
        js.line("        }");
        js.line("      });");
        js.line("    }");
        js.line("    if (!supported) {");
        js.line("      AXT.showOverlay(AXT.WEBXR_UNAVAILABLE_MESSAGE + \" - showing inline preview. Open this HTTPS page in ChromiumXR on Steam Frame to enter immersive VR.\", false);");
        js.line("    }");
        js.line("    return ctx;");
        js.line("  }");
        js.line("};");
        js.line("");
        js.line("globalThis.AXT = AXT;");
        js.line("export { AXT, THREE };");
        return js.build();
    }

    @Override
    public String getSceneScript() {
        JsBuilder js = new JsBuilder();
        js.line(threeImport.toImportLine());
        js.line("import { AXT } from " + JsBuilder.string(RUNTIME_PATH) + ";");
        js.line("");
        js.line("export function createDefaultScene() {");
        js.line("  const ctx = AXT.createScene();");
        js.line("  ctx.camera.position.set(0, 1.6, 3);");
        js.line("  return ctx;");
        js.line("}");
        js.line("");
        js.line("export default createDefaultScene;");
        return js.build();
    }
}
