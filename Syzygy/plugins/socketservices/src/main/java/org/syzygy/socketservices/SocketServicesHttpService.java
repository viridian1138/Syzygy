/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import com.sun.net.httpserver.HttpsParameters;

import org.syzygy.core.web.ContentContributor;
import org.syzygy.core.web.HttpRequestInfo;

public final class SocketServicesHttpService implements HttpService {

    public static final String PLAIN_HTTP_PROPERTY = "syzygy.http.plain";
    private static final String KEYSTORE_RESOURCE = "/syzygy-keystore.p12";
    private static final String KEYSTORE_PASSWORD = "syzygy";

    private final Object lock = new Object();
    private HttpServer server;
    private ExecutorService executor;
    private int port;
    private boolean https;
    private volatile ContentContributorRegistry contentRegistry;

    @Override
    public void start(int port) throws Exception {
        synchronized (lock) {
            if (server != null) {
                throw new SocketServicesException("SocketServices server already started");
            }
            if (port < 0 || port > 65535) {
                throw new SocketServicesException("Invalid port: " + port);
            }
            this.https = !Boolean.getBoolean(PLAIN_HTTP_PROPERTY);
            InetSocketAddress address = new InetSocketAddress("127.0.0.1", port);
            if (https) {
                HttpsServer httpsServer = HttpsServer.create(address, 0);
                SSLContext sslContext = createSslContext();
                httpsServer.setHttpsConfigurator(new HttpsConfigurator(sslContext) {
                    @Override
                    public void configure(HttpsParameters params) {
                        try {
                            SSLContext c = getSSLContext();
                            params.setSSLParameters(c.getDefaultSSLParameters());
                        } catch (Exception e) {
                            // use defaults
                        }
                    }
                });
                server = httpsServer;
            } else {
                server = HttpServer.create(address, 0);
            }
            executor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "syzygy-socketservices");
                t.setDaemon(true);
                return t;
            });
            server.setExecutor(executor);
            server.createContext("/", this::handleRoot);
            server.start();
            this.port = server.getAddress().getPort();
        }
    }

    @Override
    public void stop() {
        synchronized (lock) {
            if (server != null) {
                server.stop(0);
                server = null;
            }
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
        }
    }

    @Override
    public String getBaseUrl() {
        synchronized (lock) {
            if (server == null) {
                return null;
            }
            return (https ? "https" : "http") + "://127.0.0.1:" + port + "/";
        }
    }

    @Override
    public void addHandler(String contextPath, HttpHandler handler) {
        Objects.requireNonNull(handler, "handler");
        synchronized (lock) {
            if (server == null) {
                throw new SocketServicesException("Server not started");
            }
            server.createContext(contextPath, handler);
        }
    }

    public void setContentRegistry(ContentContributorRegistry contentRegistry) {
        this.contentRegistry = contentRegistry;
    }

    @Override
    public boolean isRunning() {
        synchronized (lock) {
            return server != null;
        }
    }

    private void handleRoot(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path)) {
            byte[] body = ("<html><head><title>Syzygy</title></head><body>"
                    + "<h1>Syzygy</h1><p>Status: running</p></body></html>")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
            return;
        }

        ContentContributorRegistry registry = this.contentRegistry;
        ContentContributor contributor = registry == null ? null : registry.resolve(path);
        if (contributor == null) {
            send(exchange, 404, "text/plain; charset=utf-8", "Not Found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        try {
            byte[] requestBody = exchange.getRequestBody() == null ? new byte[0] : exchange.getRequestBody().readAllBytes();
            HttpRequestInfo req = new HttpRequestInfo(
                    exchange.getRequestMethod(),
                    path,
                    exchange.getRequestURI().getRawQuery(),
                    flattenHeaders(exchange),
                    requestBody);
            byte[] response = contributor.handle(req);
            if (response == null) {
                response = new byte[0];
            }
            String type = contributor.contentType();
            if (type == null || type.isBlank()) {
                type = "application/octet-stream";
            }
            send(exchange, 200, type, response);
        } catch (Throwable t) {
            System.err.println("[socketservices] Content contributor failed for " + path + ": " + t);
            t.printStackTrace(System.err);
            try {
                send(exchange, 500, "text/plain; charset=utf-8", "Internal Server Error".getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // response may already be committed
            }
        }
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static java.util.Map<String, String> flattenHeaders(HttpExchange exchange) {
        java.util.Map<String, String> map = new java.util.LinkedHashMap<>();
        for (java.util.Map.Entry<String, java.util.List<String>> e : exchange.getRequestHeaders().entrySet()) {
            if (e.getKey() != null && e.getValue() != null && !e.getValue().isEmpty()) {
                map.put(e.getKey(), e.getValue().get(0));
            }
        }
        return map;
    }

    static SSLContext createSslContext() throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = SocketServicesHttpService.class.getResourceAsStream(KEYSTORE_RESOURCE)) {
            if (in == null) {
                throw new SocketServicesException("Missing keystore resource: " + KEYSTORE_RESOURCE);
            }
            ks.load(in, KEYSTORE_PASSWORD.toCharArray());
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, KEYSTORE_PASSWORD.toCharArray());
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ks);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(kmf.getKeyManagers(), tmf.getTrustManagers(), null);
        return ctx;
    }
}
