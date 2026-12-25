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

import java.util.Objects;

/**
 * Simple dotted numeric version for plugin dependency checks.
 */
public final class Version implements Comparable<Version> {

    private final int[] parts;
    private final String original;

    private Version(int[] parts, String original) {
        this.parts = parts;
        this.original = original;
    }

    /**
     * Parses a dotted numeric version.
     *
     * @param text version string
     * @return parsed version
     * @throws IllegalArgumentException if invalid
     */
    public static Version parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Version must not be null or blank");
        }
        String trimmed = text.trim();
        String[] tokens = trimmed.split("\\.");
        if (tokens.length == 0) {
            throw new IllegalArgumentException("Invalid version: " + text);
        }
        int[] parts = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            if (token.isEmpty()) {
                throw new IllegalArgumentException("Invalid version: " + text);
            }
            for (int j = 0; j < token.length(); j++) {
                if (!Character.isDigit(token.charAt(j))) {
                    throw new IllegalArgumentException("Invalid version: " + text);
                }
            }
            try {
                parts[i] = Integer.parseInt(token);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid version: " + text, e);
            }
        }
        return new Version(parts, trimmed);
    }

    @Override
    public int compareTo(Version other) {
        Objects.requireNonNull(other, "other");
        int max = Math.max(parts.length, other.parts.length);
        for (int i = 0; i < max; i++) {
            int a = i < parts.length ? parts[i] : 0;
            int b = i < other.parts.length ? other.parts[i] : 0;
            if (a != b) {
                return Integer.compare(a, b);
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Version)) {
            return false;
        }
        return compareTo((Version) obj) == 0;
    }

    @Override
    public int hashCode() {
        int max = parts.length;
        while (max > 1 && parts[max - 1] == 0) {
            max--;
        }
        int result = 1;
        for (int i = 0; i < max; i++) {
            result = 31 * result + parts[i];
        }
        return result;
    }

    @Override
    public String toString() {
        return original;
    }
}
