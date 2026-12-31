/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.syzygy.core.usage.Usage;
import org.syzygy.core.usage.UsageListener;
import org.syzygy.core.usage.UsageRegistry;

public final class UsageRegistryImpl implements UsageRegistry {

    public interface Instantiator {
        Object instantiate(Usage usage) throws Exception;
    }

    private final Object lock = new Object();
    private final Set<String> usagePointIds = new LinkedHashSet<>();
    private final Map<String, List<Usage>> usagesByPoint = new LinkedHashMap<>();
    private final Map<String, Set<String>> pointsByPlugin = new LinkedHashMap<>();
    private final Map<String, List<UsageListener>> listenersByPoint = new LinkedHashMap<>();
    private volatile Instantiator instantiator;

    public void setInstantiator(Instantiator instantiator) {
        this.instantiator = instantiator;
    }

    @Override
    public Set<String> getUsagePointIds() {
        synchronized (lock) {
            return Collections.unmodifiableSet(new LinkedHashSet<>(usagePointIds));
        }
    }

    @Override
    public List<Usage> getUsages(String usagePointId) {
        synchronized (lock) {
            return snapshot(usagePointId);
        }
    }

    @Override
    public void addUsageListener(String usagePointId, UsageListener listener) {
        Objects.requireNonNull(usagePointId, "usagePointId");
        Objects.requireNonNull(listener, "listener");
        synchronized (lock) {
            List<UsageListener> list = listenersByPoint.computeIfAbsent(usagePointId, k -> new ArrayList<>());
            if (!list.contains(listener)) {
                list.add(listener);
            }
        }
    }

    @Override
    public Object instantiate(Usage usage) throws Exception {
        Instantiator i = this.instantiator;
        if (i == null) {
            throw new IllegalStateException("No usage instantiator configured");
        }
        return i.instantiate(usage);
    }

    @Override
    public void removeUsageListener(String usagePointId, UsageListener listener) {
        Objects.requireNonNull(usagePointId, "usagePointId");
        synchronized (lock) {
            List<UsageListener> list = listenersByPoint.get(usagePointId);
            if (list != null) {
                list.remove(listener);
                if (list.isEmpty()) {
                    listenersByPoint.remove(usagePointId);
                }
            }
        }
    }

    public int listenerCount(String usagePointId) {
        Objects.requireNonNull(usagePointId, "usagePointId");
        synchronized (lock) {
            List<UsageListener> list = listenersByPoint.get(usagePointId);
            return list == null ? 0 : list.size();
        }
    }

    public void registerPlugin(String pluginId, List<String> declaredPoints, List<Usage> contributedUsages) {
        Map<String, List<Usage>> changed = new LinkedHashMap<>();
        synchronized (lock) {
            Set<String> ownedPoints = pointsByPlugin.computeIfAbsent(pluginId, k -> new LinkedHashSet<>());
            if (declaredPoints != null) {
                for (String p : declaredPoints) {
                    if (p == null) continue;
                    usagePointIds.add(p);
                    usagesByPoint.computeIfAbsent(p, k -> new ArrayList<>());
                    ownedPoints.add(p);
                }
            }
            if (contributedUsages != null) {
                for (Usage u : contributedUsages) {
                    if (u == null) continue;
                    usagePointIds.add(u.pointId());
                    usagesByPoint.computeIfAbsent(u.pointId(), k -> new ArrayList<>()).add(u);
                    changed.put(u.pointId(), snapshot(u.pointId()));
                }
            }
        }
        fire(changed);
    }

    public void unregisterPlugin(String pluginId) {
        Map<String, List<Usage>> changed = new LinkedHashMap<>();
        synchronized (lock) {
            pointsByPlugin.remove(pluginId);
            for (Map.Entry<String, List<Usage>> e : usagesByPoint.entrySet()) {
                List<Usage> list = e.getValue();
                boolean removed = list.removeIf(u -> pluginId.equals(u.providingPluginId()));
                if (removed) {
                    changed.put(e.getKey(), snapshot(e.getKey()));
                }
            }
            for (String point : new ArrayList<>(usagePointIds)) {
                boolean stillDeclared = pointsByPlugin.values().stream().anyMatch(s -> s.contains(point));
                List<Usage> remaining = usagesByPoint.get(point);
                if (!stillDeclared && (remaining == null || remaining.isEmpty())) {
                    usagePointIds.remove(point);
                    usagesByPoint.remove(point);
                }
            }
        }
        fire(changed);
    }

    private List<Usage> snapshot(String pointId) {
        List<Usage> list = usagesByPoint.get(pointId);
        if (list == null || list.isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    private void fire(Map<String, List<Usage>> changed) {
        for (Map.Entry<String, List<Usage>> e : changed.entrySet()) {
            List<UsageListener> listeners;
            synchronized (lock) {
                List<UsageListener> l = listenersByPoint.get(e.getKey());
                listeners = (l == null) ? Collections.emptyList() : new ArrayList<>(l);
            }
            for (UsageListener listener : listeners) {
                listener.usagesChanged(e.getKey(), e.getValue());
            }
        }
    }
}
