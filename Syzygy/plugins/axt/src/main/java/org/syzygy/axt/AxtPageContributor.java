/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

/**
 * Serves the ArtScene HTML bootstrap page at /axt/ and /axt/index.html.
 */
public final class AxtPageContributor implements ContentContributor {

    @Override
    public String pathPrefix() {
        return "/axt/";
    }

    @Override
    public String contentType() {
        return "text/html; charset=utf-8";
    }

    @Override
    public byte[] handle(HttpRequestInfo request) throws IOException {
        String path = request.path();
        if (!"/axt/".equals(path) && !AxtServiceImpl.PAGE_PATH.equals(path)) {
            return "Not Found".getBytes(StandardCharsets.UTF_8);
        }
        return getPageHtml().getBytes(StandardCharsets.UTF_8);
    }

    public static String getPageHtml() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Syzygy ArtScene - WebXR</title>
                  <style>
                    html, body { margin: 0; width: 100%; height: 100%; overflow: hidden; background: #0b1018; }
                    #axt-canvas { display: block; width: 100%; height: 100%; }
                    #axt-enter-vr {
                      position: fixed; bottom: 24px; left: 50%; transform: translateX(-50%);
                      padding: 12px 24px; font: 16px sans-serif; color: #fff;
                      background: #2266aa; border: 0; border-radius: 8px; z-index: 30; cursor: pointer;
                    }
                    #axt-enter-vr:disabled { opacity: 0.5; cursor: default; }
                  </style>
                </head>
                <body>
                  <canvas id="axt-canvas"></canvas>
                  <button id="axt-enter-vr" type="button" disabled>Enter VR</button>
                  <script type="module">
                    import { AXT } from "/axt/axt-runtime.js";
                    import { createScene } from "/axt/scene";

                    (async function () {
                      let nextFrame = 0;
                      let updating = false;
                      let ctrlUpdating = false;
                      let ctx = null;
                      ctx = await AXT.boot(createScene, {
                        optionalFeatures: ["local-floor", "bounded-floor", "hand-tracking"],
                        onFrame: function (tick) {
                          if (!ctx) { return; }
                          if (tick % 6 === 0 && !ctrlUpdating) {
                            ctrlUpdating = true;
                            fetch("/axt/controller-update")
                              .then(function (r) { return r.ok ? r.text() : null; })
                              .then(function (script) {
                                if (script && script.trim()) { AXT.applyUpdateScript(script, ctx); }
                              })
                              .catch(function () { })
                              .finally(function () { ctrlUpdating = false; });
                          }
                          if (tick % 30 === 0 && !updating) {
                            updating = true;
                            fetch("/axt/animation?frame=" + (nextFrame++))
                              .then(function (r) { return r.ok ? r.text() : null; })
                              .then(function (script) {
                                if (script) { AXT.applyUpdateScript(script, ctx); }
                              })
                              .catch(function () { })
                              .finally(function () { updating = false; });
                          }
                        }
                      });
                      globalThis.artScene = ctx;
                    })();
                  </script>
                </body>
                </html>
                """;
    }
}
