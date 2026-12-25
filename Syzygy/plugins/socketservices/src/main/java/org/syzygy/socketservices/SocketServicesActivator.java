/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import org.syzygy.core.GlobalProperties;
import org.syzygy.core.plugin.PluginActivator;
import org.syzygy.core.plugin.PluginContext;

public final class SocketServicesActivator implements PluginActivator {

    private final SocketServicesHttpService service = new SocketServicesHttpService();

    @Override
    public void start(PluginContext context) throws Exception {
        String raw = context.getProperty(GlobalProperties.PORT_KEY);
        if (raw == null || raw.isBlank()) {
            throw new SocketServicesException("Missing required property: " + GlobalProperties.PORT_KEY);
        }
        final int port;
        try {
            port = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new SocketServicesException("Invalid port property '" + GlobalProperties.PORT_KEY + "': " + raw, e);
        }
        if (port < 0 || port > 65535) {
            throw new SocketServicesException("Port out of range for " + GlobalProperties.PORT_KEY + ": " + port);
        }
        service.setContentRegistry(new ContentContributorRegistry(context.getUsageRegistry()));
        service.start(port);
        context.registerService(HttpService.class, service);
    }

    @Override
    public void stop() {
        service.stop();
    }

    HttpService service() {
        return service;
    }
}
