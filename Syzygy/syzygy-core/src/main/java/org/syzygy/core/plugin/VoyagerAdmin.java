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

package org.syzygy.core.plugin;

import java.util.List;

import org.syzygy.core.PreStopHook;

/**
 * Administrative control surface for Voyager.
 */
public interface VoyagerAdmin {

    List<String> getRecursiveStopSet(String pluginId);

    StopPlan planStop(String pluginId);

    void stopRecursive(String pluginId);

    StopValidation validateStop(String pluginId);

    void registerPreStopHook(PreStopHook hook);
}
