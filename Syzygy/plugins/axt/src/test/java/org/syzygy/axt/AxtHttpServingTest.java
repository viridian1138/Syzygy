/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.socketservices.ContentContributorRegistry;
import org.syzygy.socketservices.SocketServicesHttpService;

public final class AxtHttpServingTest {
    private AxtHttpServingTest() {}

    public static void testServesAxtRuntimeAndThree() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        MutableUsages usages = new MutableUsages();
        usages.add(new Usage("axt#1", ContentContributorRegistry.USAGE_POINT_ID, AxtRuntimeContributor.class.getName(), Map.of(), "syzygy.axt"));
        usages.add(new Usage("axt#2", ContentContributorRegistry.USAGE_POINT_ID, ThreeModuleContributor.class.getName(), Map.of(), "syzygy.axt"));
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.setContentRegistry(new ContentContributorRegistry(usages));
            svc.start(0);
            String base = svc.getBaseUrl();

            HttpResult three = get(base + "axt/three.module.js");
            assertEquals(200, three.status);
            assertTrue(three.contentType != null && three.contentType.contains("javascript"), String.valueOf(three.contentType));
            assertTrue(three.body.contains("REVISION"), "three.module.js missing REVISION");

            HttpResult runtime = get(base + "axt/axt-runtime.js");
            assertEquals(200, runtime.status);
            assertTrue(runtime.body.contains("import * as THREE"), runtime.body);
            assertTrue(runtime.body.contains("globalThis.AXT = AXT"), runtime.body);
        } finally {
            svc.stop();
            if (prev == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    private static HttpResult get(String url) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        int status = conn.getResponseCode();
        InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String body = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        String contentType = conn.getHeaderField("Content-Type");
        conn.disconnect();
        return new HttpResult(status, contentType, body);
    }

    private static final class HttpResult {
        final int status; final String contentType; final String body;
        HttpResult(int status, String contentType, String body) { this.status = status; this.contentType = contentType; this.body = body; }
    }

    private static final class MutableUsages implements UsageRegistry {
        private final List<Usage> usages = new ArrayList<>();
        public synchronized void add(Usage usage) { usages.add(usage); }
        @Override public synchronized Set<String> getUsagePointIds() { return Set.of(ContentContributorRegistry.USAGE_POINT_ID); }
        @Override public synchronized List<Usage> getUsages(String usagePointId) { return new ArrayList<>(usages); }
        @Override public Object instantiate(Usage usage) throws Exception {
            Class<?> cls = Class.forName(usage.className(), true, AxtHttpServingTest.class.getClassLoader());
            return cls.getDeclaredConstructor().newInstance();
        }
        @Override public void addUsageListener(String usagePointId, UsageListener listener) { }
        @Override public void removeUsageListener(String usagePointId, UsageListener listener) { }
    }
}
