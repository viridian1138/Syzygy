/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.voyager.fixtures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Recording {
    private static final List<String> EVENTS = Collections.synchronizedList(new ArrayList<>());

    private Recording() {}

    public static void clear() { EVENTS.clear(); }
    public static void add(String e) { EVENTS.add(e); }
    public static List<String> snapshot() { synchronized (EVENTS) { return new ArrayList<>(EVENTS); } }
}
