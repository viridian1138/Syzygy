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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Version range supporting bracketed intervals and comma-separated lists.
 */
public final class VersionRange {

    private final List<Interval> intervals;
    private final String original;

    private VersionRange(List<Interval> intervals, String original) {
        this.intervals = intervals;
        this.original = original;
    }

    /**
     * Parses a version range string.
     *
     * <p>Supported forms: {@code [a,b)}, {@code (a,b]}, {@code [a]}, and comma lists of intervals.</p>
     *
     * @param text range text
     * @return parsed range
     * @throws IllegalArgumentException if invalid
     */
    public static VersionRange parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Version range must not be null or blank");
        }
        String trimmed = text.trim();
        List<Interval> intervals = new ArrayList<>();
        int i = 0;
        while (i < trimmed.length()) {
            char start = trimmed.charAt(i);
            if (start != '[' && start != '(') {
                throw new IllegalArgumentException("Invalid version range: " + text);
            }
            int end = findClosing(trimmed, i);
            String inside = trimmed.substring(i + 1, end).trim();
            char close = trimmed.charAt(end);
            if (close != ']' && close != ')') {
                throw new IllegalArgumentException("Invalid version range: " + text);
            }
            if (inside.isEmpty()) {
                throw new IllegalArgumentException("Invalid version range: " + text);
            }
            String[] parts = inside.split(",");
            if (parts.length == 1) {
                if (start != '[' || close != ']') {
                    throw new IllegalArgumentException("Invalid exact version range: " + text);
                }
                Version exact = Version.parse(parts[0].trim());
                intervals.add(new Interval(exact, true, exact, true));
            } else if (parts.length == 2) {
                Version lower = Version.parse(parts[0].trim());
                Version upper = Version.parse(parts[1].trim());
                if (lower.compareTo(upper) > 0) {
                    throw new IllegalArgumentException("Invalid version range (lower > upper): " + text);
                }
                intervals.add(new Interval(lower, start == '[', upper, close == ']'));
            } else {
                throw new IllegalArgumentException("Invalid version range: " + text);
            }
            i = end + 1;
            while (i < trimmed.length() && Character.isWhitespace(trimmed.charAt(i))) {
                i++;
            }
            if (i < trimmed.length()) {
                if (trimmed.charAt(i) != ',') {
                    throw new IllegalArgumentException("Invalid version range: " + text);
                }
                i++;
                while (i < trimmed.length() && Character.isWhitespace(trimmed.charAt(i))) {
                    i++;
                }
                if (i >= trimmed.length()) {
                    throw new IllegalArgumentException("Invalid version range: " + text);
                }
            }
        }
        if (intervals.isEmpty()) {
            throw new IllegalArgumentException("Invalid version range: " + text);
        }
        return new VersionRange(Collections.unmodifiableList(intervals), trimmed);
    }

    private static int findClosing(String text, int start) {
        char open = text.charAt(start);
        char close = open == '[' ? ']' : ')';
        // Find next matching close bracket of either type at same level.
        for (int i = start + 1; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ']' || ch == ')') {
                return i;
            }
            if (ch == '[' || ch == '(') {
                throw new IllegalArgumentException("Invalid nested version range: " + text);
            }
        }
        throw new IllegalArgumentException("Unclosed version range: " + text);
    }

    /**
     * Checks whether a version is contained.
     *
     * @param version version string
     * @return true if contained
     */
    public boolean contains(String version) {
        return contains(Version.parse(version));
    }

    /**
     * Checks whether a version is contained.
     *
     * @param version version
     * @return true if contained
     */
    public boolean contains(Version version) {
        Objects.requireNonNull(version, "version");
        for (Interval interval : intervals) {
            if (interval.contains(version)) {
                return true;
            }
        }
        return false;
    }

    public List<Interval> intervals() {
        return intervals;
    }

    @Override
    public String toString() {
        return original;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof VersionRange)) {
            return false;
        }
        VersionRange other = (VersionRange) obj;
        return intervals.equals(other.intervals);
    }

    @Override
    public int hashCode() {
        return intervals.hashCode();
    }

    /**
     * A single inclusive/exclusive version interval.
     */
    public static final class Interval {
        private final Version lower;
        private final boolean lowerInclusive;
        private final Version upper;
        private final boolean upperInclusive;

        private Interval(Version lower, boolean lowerInclusive, Version upper, boolean upperInclusive) {
            this.lower = lower;
            this.lowerInclusive = lowerInclusive;
            this.upper = upper;
            this.upperInclusive = upperInclusive;
        }

        public boolean contains(Version version) {
            int lowerCmp = version.compareTo(lower);
            if (lowerCmp < 0 || (lowerCmp == 0 && !lowerInclusive)) {
                return false;
            }
            int upperCmp = version.compareTo(upper);
            if (upperCmp > 0 || (upperCmp == 0 && !upperInclusive)) {
                return false;
            }
            return true;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof Interval)) {
                return false;
            }
            Interval other = (Interval) obj;
            return lowerInclusive == other.lowerInclusive
                    && upperInclusive == other.upperInclusive
                    && lower.equals(other.lower)
                    && upper.equals(other.upper);
        }

        @Override
        public int hashCode() {
            return Objects.hash(lower, lowerInclusive, upper, upperInclusive);
        }

        @Override
        public String toString() {
            return (lowerInclusive ? "[" : "(") + lower + "," + upper + (upperInclusive ? "]" : ")");
        }
    }
}
