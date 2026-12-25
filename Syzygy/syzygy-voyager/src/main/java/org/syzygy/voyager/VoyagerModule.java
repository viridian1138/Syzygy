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

/**
 * Placeholder for the Syzygy Voyager plugin loader module.
 *
 * <p>Real plugin discovery, dependency ordering, lifecycle, and usage registry logic is
 * added by later tasks.</p>
 */
public final class VoyagerModule {

    /** Module directory name. */
    public static final String NAME = "syzygy-voyager";

    private VoyagerModule() {
        // utility class
    }
}
