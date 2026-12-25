/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.syzygy.axt.event.AxtEvent;
import org.syzygy.axt.event.AxtEventBus;
import org.syzygy.axt.event.AxtEventContributor;
import org.syzygy.core.json.JsonException;
import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.socketservices.ContentContributorRegistry;
import org.syzygy.socketservices.SocketServicesHttpService;

public final class AxtEventEndpointTest {
    private AxtEventEndpointTest() {}

    public static void testPostEventDispatchesToBus() throws Exception {
        AxtEventBus bus = new AxtEventBus();
        List<AxtEvent> received = new ArrayList<>();
        bus.addHandler(received::add);

        String prev = System.getProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
        System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, "true");
        MutableUsages usages = new MutableUsages(bus);
        usages.add(new Usage("axt#event", ContentContributorRegistry.USAGE_POINT_ID,
                AxtEventContributor.class.getName(), Map.of(), "syzygy.axt"));
        SocketServicesHttpService svc = new SocketServicesHttpService();
        try {
            svc.setContentRegistry(new ContentContributorRegistry(usages));
            svc.start(0);
            String url = svc.getBaseUrl() + "axt/event";

            HttpResult click = request("POST", url,
                    "{\"type\":\"click\",\"target\":\"axtButton_1\",\"payload\":{\"state\":\"select\"}}");
            assertEquals(200, click.status);
            assertTrue(click.body.contains("\"ok\":true"), click.body);
            assertTrue(click.body.contains("\"type\":\"click\""), click.body);
            assertEquals(1, received.size());
            assertEquals("click", received.get(0).type());
            assertEquals("axtButton_1", received.get(0).target());
            assertEquals("select", received.get(0).payload().get("state"));

            HttpResult bad = request("POST", url, "{not json");
            assertEquals(200, bad.status);
            assertTrue(bad.body.contains("\"ok\":false"), bad.body);
            assertEquals(1, received.size());

            HttpResult get = request("GET", url, null);
            assertTrue(get.body.contains("POST required"), get.body);
            assertEquals(1, received.size());
        } finally {
            svc.stop();
            if (prev == null) System.clearProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY);
            else System.setProperty(SocketServicesHttpService.PLAIN_HTTP_PROPERTY, prev);
        }
    }

    public static void testParseEvent() {
        AxtEvent event = AxtEvent.parse("{\"type\":\"select\",\"target\":\"selectableText_1\",\"payload\":{\"expansion\":2.5}}");
        assertEquals("select", event.type());
        assertEquals("selectableText_1", event.target());
        assertTrue(Math.abs(2.5 - ((Number) event.payload().get("expansion")).doubleValue()) < 0.000001);
        assertThrows(JsonException.class, () -> AxtEvent.parse("{\"target\":\"x\"}"));
    }

    private static HttpResult request(String method, String url, String body) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        if (body != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        int status = conn.getResponseCode();
        InputStream is = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String response = is == null ? "" : new String(is.readAllBytes(), StandardCharsets.UTF_8);
        conn.disconnect();
        return new HttpResult(status, response);
    }

    private static final class HttpResult {
        final int status;
        final String body;
        HttpResult(int status, String body) { this.status = status; this.body = body; }
    }

    private static final class MutableUsages implements UsageRegistry {
        private final AxtEventBus bus;
        private final List<Usage> usages = new ArrayList<>();
        MutableUsages(AxtEventBus bus) { this.bus = bus; }
        public synchronized void add(Usage usage) { usages.add(usage); }
        @Override public synchronized Set<String> getUsagePointIds() { return Set.of(ContentContributorRegistry.USAGE_POINT_ID); }
        @Override public synchronized List<Usage> getUsages(String usagePointId) { return new ArrayList<>(usages); }
        @Override public Object instantiate(Usage usage) throws Exception {
            if (AxtEventContributor.class.getName().equals(usage.className())) {
                return new AxtEventContributor(bus);
            }
            Class<?> cls = Class.forName(usage.className(), true, AxtEventEndpointTest.class.getClassLoader());
            return cls.getDeclaredConstructor().newInstance();
        }
        @Override public void addUsageListener(String usagePointId, UsageListener listener) { }
        @Override public void removeUsageListener(String usagePointId, UsageListener listener) { }
    }
}
