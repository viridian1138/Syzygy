/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.syzygy.voyager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of dependency cycle detection.
 */
public final class CycleResult {

    private final List<String> path;

    private CycleResult(List<String> path) {
        this.path = path == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(path));
    }

    public static CycleResult none() {
        return new CycleResult(Collections.emptyList());
    }

    public static CycleResult of(List<String> path) {
        return new CycleResult(path);
    }

    public boolean hasCycle() {
        return !path.isEmpty();
    }

    /**
     * Returns the cycle path, or an empty list when there is no cycle.
     */
    public List<String> path() {
        return path;
    }

    @Override
    public String toString() {
        return hasCycle() ? "CycleResult{path=" + path + "}" : "CycleResult{none}";
    }
}
