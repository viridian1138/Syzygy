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

package org.syzygy.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thread-safe bounded in-memory implementation of ErrorLogService.
 */
public final class InMemoryErrorLogService implements ErrorLogService {

    public static final InMemoryErrorLogService SHARED = new InMemoryErrorLogService();
    public static final int MAX_ENTRIES = 200;

    private final List<String> entries = new ArrayList<>();

    @Override
    public synchronized void append(String message) {
        entries.add(Objects.requireNonNull(message, "message"));
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(0);
        }
    }

    @Override
    public synchronized List<String> entries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    @Override
    public synchronized List<String> recentEntries(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        int from = Math.max(0, entries.size() - limit);
        return Collections.unmodifiableList(new ArrayList<>(entries.subList(from, entries.size())));
    }

    public synchronized void clear() {
        entries.clear();
    }
}
