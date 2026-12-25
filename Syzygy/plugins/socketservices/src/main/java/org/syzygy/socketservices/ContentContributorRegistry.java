/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.socketservices;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageRegistry;
import org.syzygy.core.web.ContentContributor;

public final class ContentContributorRegistry {

    public static final String USAGE_POINT_ID = "syzygy.socketservices.content";

    private final UsageRegistry usageRegistry;

    public ContentContributorRegistry(UsageRegistry usageRegistry) {
        this.usageRegistry = usageRegistry;
    }

    public ContentContributor resolve(String path) {
        List<Entry> matches = new ArrayList<>();
        for (Usage usage : usageRegistry.getUsages(USAGE_POINT_ID)) {
            ContentContributor contributor = instantiate(usage);
            if (contributor == null) {
                continue;
            }
            String prefix = contributor.pathPrefix();
            if (prefix != null && path.startsWith(prefix)) {
                matches.add(new Entry(prefix.length(), contributor.priority(), contributor));
            }
        }
        if (matches.isEmpty()) {
            return null;
        }
        matches.sort(Comparator
                .comparingInt((Entry e) -> e.prefixLength).reversed()
                .thenComparing(Comparator.comparingInt((Entry e) -> e.priority).reversed()));
        return matches.get(0).contributor;
    }

    private ContentContributor instantiate(Usage usage) {
        String className = usage.className();
        if (className == null || className.isBlank()) {
            return null;
        }
        try {
            Object obj = usageRegistry.instantiate(usage);
            if (!(obj instanceof ContentContributor)) {
                System.err.println("[socketservices] Content contributor does not implement ContentContributor: " + className);
                return null;
            }
            return (ContentContributor) obj;
        } catch (Throwable t) {
            System.err.println("[socketservices] Failed to instantiate content contributor " + className + ": " + t);
            return null;
        }
    }

    private static final class Entry {
        final int prefixLength;
        final int priority;
        final ContentContributor contributor;
        Entry(int prefixLength, int priority, ContentContributor contributor) {
            this.prefixLength = prefixLength;
            this.priority = priority;
            this.contributor = contributor;
        }
    }
}
