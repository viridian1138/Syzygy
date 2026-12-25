/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.plugin.PluginContext;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.socketservices.HttpService;
import org.syzygy.socketservices.SocketServicesActivator;
import org.syzygy.socketservices.SocketServicesException;
import org.syzygy.socketservices.SocketServicesHttpService;

public final class SocketServicesHttpTest {

    private SocketServicesHttpTest() {}

    public static void testPlainHttpServesRootAndStops() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.start(0);
            assertTrue(svc.isRunning());
            String base = svc.getBaseUrl();
            assertNotNull(base);
            assertTrue(base.startsWith("http://127.0.0.1:"), base);

            HttpResult res = httpGet(base);
            assertEquals(200, res.status);
            assertTrue(res.body.contains("Syzygy"), res.body);
            assertTrue(res.body.contains("running"), res.body);

            HttpResult notFound = httpGet(base + "nope");
            assertEquals(404, notFound.status);

            svc.stop();
            assertTrue(!svc.isRunning());
            final String stoppedBase = base;
            try {
                httpGet(stoppedBase);
                throw new AssertionError("expected connection failure after stop");
            } catch (AssertionError e) {
                throw e;
            } catch (Exception expected) {
                // expected
            }
        } finally {
            svc.stop();
            restoreProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    public static void testHttpsServesRoot() throws Exception {
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.start(0);
            String base = svc.getBaseUrl();
            assertNotNull(base);
            assertTrue(base.startsWith("https://127.0.0.1:"), base);

            HttpResult res = httpsGetPermissive(base);
            assertEquals(200, res.status);
            assertTrue(res.body.contains("Syzygy"), res.body);
        } finally {
            svc.stop();
            restoreProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    public static void testActivatorRequiresPortProperty() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        try {
            SocketServicesActivator activator = new SocketServicesActivator();
            SocketServicesException ex = null;
            try { activator.start(new TestContext(props, new FakeServices(), new FakeUsages())); }
            catch (SocketServicesException e) { ex = e; }
            catch (Exception e) { throw new RuntimeException(e); }
            assertNotNull(ex);
            assertTrue(ex.getMessage().contains(GlobalProperties.PORT_KEY), ex.getMessage());

            props.set(GlobalProperties.PORT_KEY, "not-a-number");
            SocketServicesException ex2 = null;
            try { activator.start(new TestContext(props, new FakeServices(), new FakeUsages())); }
            catch (SocketServicesException e) { ex2 = e; }
            catch (Exception e) { throw new RuntimeException(e); }
            assertNotNull(ex2);
            assertTrue(ex2.getMessage().contains("Invalid port"), ex2.getMessage());
        } finally {
            props.clear();
            restoreProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    public static void testActivatorStartsAndRegistersService() throws Exception {
        GlobalProperties props = GlobalProperties.getInstance();
        props.clear();
        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        try {
            props.set(GlobalProperties.PORT_KEY, "0");
            FakeServices services = new FakeServices();
            SocketServicesActivator activator = new SocketServicesActivator();
            activator.start(new TestContext(props, services, new FakeUsages()));
            try {
                Object registered = services.lastService;
                assertNotNull(registered);
                assertTrue(registered instanceof HttpService, "registered: " + registered);
                HttpService http = (HttpService) registered;
                HttpResult res = httpGet(http.getBaseUrl());
                assertEquals(200, res.status);
                assertTrue(res.body.contains("Syzygy"), res.body);
            } finally {
                activator.stop();
            }
        } finally {
            props.clear();
            restoreProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    private static void restoreProperty(String key, String value) {
        if (value == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, value);
        }
    }

    private static HttpResult httpGet(String urlStr) throws Exception {
        URL url = URI.create(urlStr).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        conn.setRequestMethod("GET");
        return readResult(conn);
    }

    private static HttpResult httpsGetPermissive(String urlStr) throws Exception {
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(null, new TrustManager[] { new X509TrustManager() {
            public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[0]; }
            public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) { }
            public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) { }
        } }, new java.security.SecureRandom());
        HostnameVerifier hv = (hostname, session) -> true;
        HttpsURLConnection conn = (HttpsURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setSSLSocketFactory(ssl.getSocketFactory());
        conn.setHostnameVerifier(hv);
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2000);
        conn.setRequestMethod("GET");
        return readResult(conn);
    }

    private static HttpResult readResult(HttpURLConnection conn) throws Exception {
        int status = conn.getResponseCode();
        InputStream is = (status >= 400) ? conn.getErrorStream() : conn.getInputStream();
        String body = "";
        if (is != null) {
            try (InputStream in = is) {
                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        conn.disconnect();
        return new HttpResult(status, body);
    }

    private static final class HttpResult {
        final int status;
        final String body;
        HttpResult(int status, String body) { this.status = status; this.body = body; }
    }

    private static final class TestContext implements PluginContext {
        private final GlobalProperties props;
        private final FakeServices services;
        private final UsageRegistry usages;
        TestContext(GlobalProperties props, FakeServices services, UsageRegistry usages) {
            this.props = props; this.services = services; this.usages = usages;
        }
        public String getProperty(String key) { return props.get(key); }
        public <T> T getService(Class<T> type) { return services.get(type); }
        public <T> void registerService(Class<T> type, T impl) { services.register(type, impl); }
        public void registerPreStopHook(org.syzygy.core.PreStopHook hook) { }
        public UsageRegistry getUsageRegistry() { return usages; }
        public org.syzygy.core.plugin.VoyagerAdmin getVoyagerAdmin() { return null; }
    }

    private static final class FakeServices {
        Object lastService;
        public <T> void register(Class<T> type, T service) { lastService = service; }
        @SuppressWarnings("unchecked")
        public <T> T get(Class<T> type) { return type.isInstance(lastService) ? (T) lastService : null; }
    }

    private static final class FakeUsages implements UsageRegistry {
        public java.util.Set<String> getUsagePointIds() { return java.util.Set.of(); }
        public java.util.List<org.syzygy.core.usage.Usage> getUsages(String usagePointId) { return java.util.List.of(); }
        public Object instantiate(org.syzygy.core.usage.Usage usage) { throw new UnsupportedOperationException(); }
        public void addUsageListener(String usagePointId, org.syzygy.core.usage.UsageListener listener) { }
        public void removeUsageListener(String usagePointId, org.syzygy.core.usage.UsageListener listener) { }
    }
}
