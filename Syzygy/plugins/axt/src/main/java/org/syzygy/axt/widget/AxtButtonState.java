/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt.widget;

import java.util.Locale;

public enum AxtButtonState {
    IDLE,
    HOVER,
    SELECT,
    PRESS;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
