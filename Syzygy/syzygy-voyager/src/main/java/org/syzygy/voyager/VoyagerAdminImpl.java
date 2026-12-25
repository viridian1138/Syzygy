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

import java.util.List;
import java.util.Objects;

import org.syzygy.core.PreStopHook;
import org.syzygy.core.plugin.StopPlan;
import org.syzygy.core.plugin.StopValidation;
import org.syzygy.core.plugin.VoyagerAdmin;

/**
 * VoyagerAdmin implementation.
 */
public final class VoyagerAdminImpl implements VoyagerAdmin {

    private final Voyager voyager;

    public VoyagerAdminImpl(Voyager voyager) {
        this.voyager = Objects.requireNonNull(voyager, "voyager");
    }

    @Override
    public List<String> getRecursiveStopSet(String pluginId) {
        return voyager.getRecursiveStopSet(pluginId);
    }

    @Override
    public StopPlan planStop(String pluginId) {
        return voyager.planStop(pluginId);
    }

    @Override
    public void stopRecursive(String pluginId) {
        voyager.stopRecursive(pluginId);
    }

    @Override
    public StopValidation validateStop(String pluginId) {
        return voyager.validateStop(pluginId);
    }

    @Override
    public void registerPreStopHook(PreStopHook hook) {
        voyager.registerPreStopHook(hook);
    }
}
