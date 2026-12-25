/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

public class SocketServicesException extends RuntimeException {
    public SocketServicesException(String message) { super(message); }
    public SocketServicesException(String message, Throwable cause) { super(message, cause); }
}
