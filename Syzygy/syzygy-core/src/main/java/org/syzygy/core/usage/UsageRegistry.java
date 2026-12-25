/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.usage;

import java.util.List;
import java.util.Set;

public interface UsageRegistry {
    Set<String> getUsagePointIds();
    List<Usage> getUsages(String usagePointId);
    /**
     * Instantiates the class named by a usage using the providing plugin's classloader.
     */
    Object instantiate(Usage usage) throws Exception;
    void addUsageListener(String usagePointId, UsageListener listener);
    void removeUsageListener(String usagePointId, UsageListener listener);
}
