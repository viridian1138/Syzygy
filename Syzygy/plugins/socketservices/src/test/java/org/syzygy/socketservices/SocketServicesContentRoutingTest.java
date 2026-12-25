/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class SocketServicesContentRoutingTest {

    private SocketServicesContentRoutingTest() {}

    public static void testDynamicRoutingAndPost() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        MutableUsages usages = new MutableUsages();
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.setContentRegistry(new ContentContributorRegistry(usages));
            svc.start(0);
            String base = svc.getBaseUrl();

            HttpResult missing = http("GET", base + "foo", null);
            assertEquals(404, missing.status);

            usages.add(usage("a", "/foo", FooContributor.class.getName()));
            HttpResult ok = http("GET", base + "foo?x=1", null);
            assertEquals(200, ok.status);
            assertEquals("text/plain; charset=utf-8", ok.contentType);
            assertTrue(ok.body.contains("path=/foo"), ok.body);
            assertTrue(ok.body.contains("query=x=1"), ok.body);
            assertTrue(ok.body.contains("method=GET"), ok.body);

            HttpResult post = http("POST", base + "foo", "hello".getBytes(StandardCharsets.UTF_8));
            assertEquals(200, post.status);
            assertTrue(post.body.contains("method=POST"), post.body);
            assertTrue(post.body.contains("body=hello"), post.body);

            usages.clear();
            HttpResult gone = http("GET", base + "foo", null);
            assertEquals(404, gone.status);
        } finally {
            svc.stop();
            if (prev == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    public static void testLongestPrefixAndPriorityAndFailureIsolation() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        MutableUsages usages = new MutableUsages();
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.setContentRegistry(new ContentContributorRegistry(usages));
            svc.start(0);
            String base = svc.getBaseUrl();

            usages.add(usage("low", "/a", LowContributor.class.getName()));
            usages.add(usage("high", "/a", HighContributor.class.getName()));
            usages.add(usage("specific", "/a/b", SpecificContributor.class.getName()));
            usages.add(usage("boom", "/boom", BoomContributor.class.getName()));

            HttpResult tie = http("GET", base + "a", null);
            assertEquals(200, tie.status);
            assertTrue(tie.body.contains("HIGH"), tie.body);

            HttpResult specific = http("GET", base + "a/b/c", null);
            assertEquals(200, specific.status);
            assertTrue(specific.body.contains("SPECIFIC"), specific.body);

            HttpResult boom = http("GET", base + "boom", null);
            assertEquals(500, boom.status);

            // server still alive after contributor failure
            HttpResult stillOk = http("GET", base, null);
            assertEquals(200, stillOk.status);
            assertTrue(stillOk.body.contains("Syzygy"), stillOk.body);
        } finally {
            svc.stop();
            if (prev == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    private static Usage usage(String suffix, String path, String className) {
        Map<String, String> attrs = new LinkedHashMap<>();
        attrs.put("path", path);
        return new Usage("u." + suffix, ContentContributorRegistry.USAGE_POINT_ID, className, attrs, "test.plugin");
    }

    private static HttpResult http(String method, String url, byte[] body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        conn.setRequestMethod(method);
        if (body != null) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) { os.write(body); }
        }
        int status = conn.getResponseCode();
        InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String text = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        String contentType = conn.getHeaderField("Content-Type");
        conn.disconnect();
        return new HttpResult(status, contentType, text);
    }

    private static final class HttpResult {
        final int status;
        final String contentType;
        final String body;
        HttpResult(int status, String contentType, String body) { this.status = status; this.contentType = contentType; this.body = body; }
    }

    private static final class MutableUsages implements UsageRegistry {
        private final List<Usage> usages = new ArrayList<>();
        public synchronized void add(Usage usage) { usages.add(usage); }
        public synchronized void clear() { usages.clear(); }
        @Override public synchronized Set<String> getUsagePointIds() { return Set.of(ContentContributorRegistry.USAGE_POINT_ID); }
        @Override public synchronized List<Usage> getUsages(String usagePointId) { return new ArrayList<>(usages); }
        @Override public Object instantiate(Usage usage) throws Exception {
            Class<?> cls = Class.forName(usage.className(), true, SocketServicesContentRoutingTest.class.getClassLoader());
            return cls.getDeclaredConstructor().newInstance();
        }
        @Override public void addUsageListener(String usagePointId, UsageListener listener) { }
        @Override public void removeUsageListener(String usagePointId, UsageListener listener) { }
    }

    public static final class FooContributor implements ContentContributor {
        public String pathPrefix() { return "/foo"; }
        public String contentType() { return "text/plain; charset=utf-8"; }
        public byte[] handle(HttpRequestInfo request) {
            String s = "method=" + request.method() + " path=" + request.path() + " query=" + request.query()
                    + " body=" + new String(request.body(), StandardCharsets.UTF_8);
            return s.getBytes(StandardCharsets.UTF_8);
        }
    }

    public static final class LowContributor implements ContentContributor {
        public String pathPrefix() { return "/a"; }
        public int priority() { return 1; }
        public String contentType() { return "text/plain; charset=utf-8"; }
        public byte[] handle(HttpRequestInfo request) { return "LOW".getBytes(StandardCharsets.UTF_8); }
    }

    public static final class HighContributor implements ContentContributor {
        public String pathPrefix() { return "/a"; }
        public int priority() { return 10; }
        public String contentType() { return "text/plain; charset=utf-8"; }
        public byte[] handle(HttpRequestInfo request) { return "HIGH".getBytes(StandardCharsets.UTF_8); }
    }

    public static final class SpecificContributor implements ContentContributor {
        public String pathPrefix() { return "/a/b"; }
        public int priority() { return 0; }
        public String contentType() { return "text/plain; charset=utf-8"; }
        public byte[] handle(HttpRequestInfo request) { return "SPECIFIC".getBytes(StandardCharsets.UTF_8); }
    }

    public static final class BoomContributor implements ContentContributor {
        public String pathPrefix() { return "/boom"; }
        public byte[] handle(HttpRequestInfo request) throws java.io.IOException {
            throw new java.io.IOException("boom");
        }
    }
}
