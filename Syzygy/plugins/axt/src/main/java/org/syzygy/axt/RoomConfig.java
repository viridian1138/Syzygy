/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import java.util.Objects;

/**
 * Optional room geometry configuration for AxtRoomBuilder.
 */
public final class RoomConfig {

    public static final RoomConfig DEFAULT = new RoomConfig(true, true);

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
        if (!(other instanceof RoomConfig)) {
            return false;
        }
        RoomConfig that = (RoomConfig) other;
        return walls == that.walls && desk == that.desk;
    }

    @Override
    public int hashCode() {
        return Objects.hash(walls, desk);
    }

    @Override
    public String toString() {
        return "RoomConfig{walls=" + walls + ", desk=" + desk + "}";
    }
}
