/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.core.workverse;

import java.util.Objects;

public final class RoomConfig {

    public static final RoomConfig DEFAULT = new RoomConfig(false, false);

    private final boolean walls;
    private final boolean desk;

    public RoomConfig(boolean walls, boolean desk) {
        this.walls = walls;
        this.desk = desk;
    }

    public boolean walls() { return walls; }

    public boolean desk() { return desk; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof RoomConfig)) return false;
        RoomConfig config = (RoomConfig) other;
        return walls == config.walls && desk == config.desk;
    }

    @Override
    public int hashCode() {
        return Objects.hash(walls, desk);
    }

    @Override
    public String toString() {
        return "RoomConfig[walls=" + walls + ", desk=" + desk + "]";
    }
}
