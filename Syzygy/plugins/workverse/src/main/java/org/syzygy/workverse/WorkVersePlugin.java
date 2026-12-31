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

package org.syzygy.workverse;

import org.syzygy.core.usage.WellKnownUsagePoints;
import org.syzygy.workverse.WorkVerseService;

public final class WorkVersePlugin {

    public static final String ID = "syzygy.workverse";
    public static final String ROOM_USAGE_POINT = WellKnownUsagePoints.VIRTUAL_ROOM;
    public static final String TOOL_USAGE_POINT = WellKnownUsagePoints.VIRTUAL_TOOL;
    public static final String STOP_PATH = "/workverse/stop";
    public static final String STOP_CONFIRM_PATH = "/workverse/stop/confirm";

    private static volatile WorkVerseService service;

    private WorkVersePlugin() {
    }

    public static WorkVerseService service() { return service; }

    public static void setService(WorkVerseService value) { service = value; }
}
