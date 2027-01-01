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
                + "padding:12px 16px;border-radius:6px;line-height:1.45}"
                + "#workverse-teleport-ui{position:fixed;top:16px;right:16px;background:rgba(8,12,20,.82);"
                + "padding:12px 16px;border-radius:6px}#workverse-room-select{margin-left:8px;font-size:15px}"
                + "#workverse-tools-ui{position:fixed;top:76px;right:16px;background:rgba(8,12,20,.82);"
                + "padding:12px 16px;border-radius:6px}#workverse-tools-ui label{display:block;margin-top:6px}"
                + "</style></head>\n"
                + "<body>\n"
                + "<canvas id=\"axt-canvas\"></canvas>\n"
                + "<div id=\"workverse-help\"><h1>WorkVerse</h1>"
                + "<p>Open this HTTPS page in a WebXR browser (ChromiumXR on Steam Frame), "
                + "then click <strong>Enter VR</strong> to join the room.</p>"
                + "<p>Use the controllers to point and trigger. The <strong>Teleport</strong> affordance "
                + "stays available in every room for switching rooms.</p></div>\n"
                + "<div id=\"workverse-teleport-ui\"><label for=\"workverse-room-select\">Room</label>"
                + "<select id=\"workverse-room-select\"></select></div>\n"
                + "<div id=\"workverse-tools-ui\"><strong>Tools</strong><div id=\"workverse-tool-list\"></div></div>\n"
                + "<button id=\"axt-enter-vr\">Enter VR</button>\n"
                + "<script type=\"module\">\n"
                + "import { AXT } from \"/axt/axt-runtime.js\";\n"
                + "import { createScene } from \"/workverse/scene\";\n"
                + "let ctrlUpdating = false;\n"
                + "let ctx = null;\n"
                + "ctx = await AXT.boot(createScene, {\n"
                + "  optionalFeatures: [\"local-floor\", \"bounded-floor\", \"hand-tracking\"],\n"
                + "  onFrame: function (tick) {\n"
                + "    if (!ctx || tick % 6 !== 0 || ctrlUpdating) { return; }\n"
                + "    ctrlUpdating = true;\n"
                + "    fetch(\"/axt/controller-update\")\n"
                + "      .then(function (r) { return r.ok ? r.text() : null; })\n"
                + "      .then(function (script) {\n"
                + "        if (script && script.trim()) { AXT.applyUpdateScript(script, ctx); }\n"
                + "      })\n"
                + "      .catch(function () { })\n"
                + "      .finally(function () { ctrlUpdating = false; });\n"
                + "  }\n"
                + "});\n"
                + "const teleport = globalThis.tmpObj && globalThis.tmpObj.workverse && globalThis.tmpObj.workverse.teleport;\n"
                + "if (teleport) { teleport.addEventListener(\"click\", function () { window.setTimeout(function () { window.location.reload(); }, 250); }); }\n"
                + "const select = document.getElementById(\"workverse-room-select\");\n"
                + "const toolList = document.getElementById(\"workverse-tool-list\");\n"
                + "async function postEvent(type, payload) {\n"
                + "  await fetch(\"/workverse/event\", { method: \"POST\", headers: { \"Content-Type\": \"application/json\" },\n"
                + "    body: JSON.stringify({ type: type, target: \"workverseUI\", payload: payload }) });\n"
                + "}\n"
                + "let loadedRoom = null;\n"
                + "async function refreshRooms() {\n"
                + "  const res = await fetch(\"/workverse/rooms\");\n"
                + "  const data = await res.json();\n"
                + "  if (loadedRoom === null) { loadedRoom = data.currentRoom; }\n"
                + "  else if (loadedRoom !== data.currentRoom) { window.location.reload(); return; }\n"
                + "  while (select.firstChild) select.removeChild(select.firstChild);\n"
                + "  for (const room of data.rooms) {\n"
                + "    const option = document.createElement(\"option\");\n"
                + "    option.value = room.id;\n"
                + "    option.textContent = room.displayName;\n"
                + "    if (room.id === data.currentRoom) option.selected = true;\n"
                + "    select.appendChild(option);\n"
                + "  }\n"
                + "}\n"
                + "async function refreshTools() {\n"
                + "  const res = await fetch(\"/workverse/tools\");\n"
                + "  const data = await res.json();\n"
                + "  while (toolList.firstChild) toolList.removeChild(toolList.firstChild);\n"
                + "  for (const tool of data.availableTools) {\n"
                + "    const label = document.createElement(\"label\");\n"
                + "    const box = document.createElement(\"input\");\n"
                + "    box.type = \"checkbox\";\n"
                + "    box.checked = data.roomTools.includes(tool.id);\n"
                + "    box.addEventListener(\"change\", async function () {\n"
                + "      await postEvent(box.checked ? \"workverse-add-tool\" : \"workverse-remove-tool\", { toolId: tool.id });\n"
                + "      window.location.reload();\n"
                + "    });\n"
                + "    label.appendChild(box);\n"
                + "    label.appendChild(document.createTextNode(\" \" + tool.title + (tool.is2D ? \" (2D)\" : \" (3D)\")));\n"
                + "    toolList.appendChild(label);\n"
                + "  }\n"
                + "}\n"
                + "select.addEventListener(\"change\", async function () {\n"
                + "  await postEvent(\"workverse-teleport\", { targetRoom: select.value });\n"
                + "  window.location.reload();\n"
                + "});\n"
                + "await refreshRooms();\n"
                + "await refreshTools();\n"
                + "window.setInterval(refreshRooms, 1000);\n"
                + "window.setInterval(refreshTools, 2000);\n"
                + "ctx.workverse = true;\n"
                + "</script>\n"
                + "</body></html>\n";
        return html.getBytes(StandardCharsets.UTF_8);
    }
}
