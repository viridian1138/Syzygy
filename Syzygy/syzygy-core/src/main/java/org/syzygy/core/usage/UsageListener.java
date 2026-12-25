/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.usage;

import java.util.List;

public interface UsageListener {
    void usagesChanged(String pointId, List<Usage> current);
}
