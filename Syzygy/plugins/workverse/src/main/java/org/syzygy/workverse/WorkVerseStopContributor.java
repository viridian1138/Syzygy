/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.workverse;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import org.syzygy.axt.JsBuilder;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;
import org.syzygy.workverse.WorkVerseService.StopRequestResult;

public final class WorkVerseStopContributor implements ContentContributor {

    public static final String PATH = "/workverse/stop";

    private final WorkVerseService service;

    public WorkVerseStopContributor() {
        this(WorkVersePlugin.service());
    }

    public WorkVerseStopContributor(WorkVerseService service) {
        this.service = Objects.requireNonNull(service, "service");
    }

    @Override
    public String pathPrefix() { return PATH; }

    @Override
    public String contentType() { return "application/json; charset=utf-8"; }

    @Override
    public byte[] handle(HttpRequestInfo request) {
        if (!"POST".equalsIgnoreCase(request.method())) {
            return json(false, false, null, null, "POST required", null);
        }
        try {
            Map<String, String> q = parseQuery(request.query());
            String pluginId = q.get("plugin");
            StopRequestResult result = service.userRequestStop(pluginId);
            return json(result.allowed, result.verificationRequired, result.pluginId,
                    result.affected, result.message, result.token);
        } catch (Exception e) {
            return json(false, false, null, null, String.valueOf(e.getMessage()), null);
        }
    }

    static Map<String, String> parseQuery(String query) {
        Map<String, String> out = new LinkedHashMap<>();
        if (query == null || query.isEmpty()) return out;
        for (String part : query.split("&")) {
            int eq = part.indexOf('=');
            String key = eq >= 0 ? decode(part.substring(0, eq)) : decode(part);
            String value = eq >= 0 ? decode(part.substring(eq + 1)) : "";
            out.put(key, value);
        }
        return out;
    }

    private static String decode(String s) {
        try {
            return java.net.URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return s;
        }
    }

    static byte[] json(boolean allowed, boolean verificationRequired, String pluginId,
                       java.util.List<String> affected, String message, String token) {
        StringBuilder out = new StringBuilder("{");
        out.append("\"ok\":").append(JsBuilder.bool(allowed || verificationRequired));
        out.append(",\"allowed\":").append(JsBuilder.bool(allowed));
        out.append(",\"verificationRequired\":").append(JsBuilder.bool(verificationRequired));
        if (pluginId != null) out.append(",\"pluginId\":").append(JsBuilder.string(pluginId));
        if (message != null) out.append(",\"message\":").append(JsBuilder.string(message));
        if (token != null) out.append(",\"token\":").append(JsBuilder.string(token));
        out.append(",\"affected\":").append(affected == null ? "[]" : JsBuilder.stringArray(affected));
        out.append("}\n");
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
}
