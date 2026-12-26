/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class WorkVersePageContributor implements ContentContributor {

    @Override
    public String pathPrefix() { return WorkVerseServiceImpl.PAGE_PATH; }

    @Override
    public String contentType() { return "text/html; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        String html = "<!doctype html>\n"
                + "<html lang=\"en\">\n"
                + "<head><meta charset=\"utf-8\"><title>WorkVerse</title>\n"
                + "<style>body{margin:0;background:#0b1018;color:#e8eef6;font:16px sans-serif}"
                + "#axt-enter-vr{position:fixed;bottom:24px;left:24px;padding:12px 20px;font-size:16px}"
                + "#workverse-help{position:fixed;top:16px;left:16px;max-width:420px;background:rgba(8,12,20,.82);"
                + "padding:12px 16px;border-radius:6px;line-height:1.45}</style></head>\n"
                + "<body>\n"
                + "<canvas id=\"axt-canvas\"></canvas>\n"
                + "<div id=\"workverse-help\"><h1>WorkVerse</h1>"
                + "<p>Open this HTTPS page in a WebXR browser (ChromiumXR on Steam Frame), "
                + "then click <strong>Enter VR</strong> to join the room.</p>"
                + "<p>Use the controllers to point and trigger. The <strong>Teleport</strong> affordance "
                + "stays available in every room for switching rooms.</p></div>\n"
                + "<button id=\"axt-enter-vr\">Enter VR</button>\n"
                + "<script type=\"module\">\n"
                + "import { AXT } from \"/axt/axt-runtime.js\";\n"
                + "import { createScene } from \"/workverse/scene\";\n"
                + "const ctx = await AXT.boot(createScene, { optionalFeatures: [\"local-floor\", \"bounded-floor\", \"hand-tracking\"] });\n"
                + "const teleport = globalThis.tmpObj && globalThis.tmpObj.workverse && globalThis.tmpObj.workverse.teleport;\n"
                + "if (teleport) { teleport.addEventListener(\"click\", function () { window.setTimeout(function () { window.location.reload(); }, 250); }); }\n"
                + "ctx.workverse = true;\n"
                + "</script>\n"
                + "</body></html>\n";
        return html.getBytes(StandardCharsets.UTF_8);
    }
}
