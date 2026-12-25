/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import com.sun.net.httpserver.HttpHandler;

public interface HttpService {
    void start(int port) throws Exception;
    void stop();
    String getBaseUrl();
    void addHandler(String contextPath, HttpHandler handler);
    boolean isRunning();
}
