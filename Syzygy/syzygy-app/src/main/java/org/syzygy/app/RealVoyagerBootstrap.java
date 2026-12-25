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

package org.syzygy.app;

import org.syzygy.core.GlobalProperties;
import org.syzygy.voyager.Voyager;

/**
 * Wires Syzygy startup to the real Voyager.
 */
public final class RealVoyagerBootstrap implements VoyagerBootstrap {

    private final Voyager voyager = new Voyager();

    @Override
    public void start(GlobalProperties properties) {
        voyager.start(properties);
    }

    Voyager voyager() {
        return voyager;
    }
}
