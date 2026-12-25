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

import static org.syzygy.test.Assert.assertFalse;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

/**
 * Tests for version range parsing and containment.
 */
public final class VersionRangeTest {

    private VersionRangeTest() {
        // static test methods only
    }

    public static void testInclusiveExclusiveRange() {
        VersionRange range = VersionRange.parse("[1.0.0,2.0.0)");
        assertTrue(range.contains("1.0.0"));
        assertTrue(range.contains("1.5"));
        assertFalse(range.contains("2.0.0"));
        assertFalse(range.contains("0.9.9"));
    }

    public static void testExclusiveInclusiveRange() {
        VersionRange range = VersionRange.parse("(1.0.0,2.0.0]");
        assertFalse(range.contains("1.0.0"));
        assertTrue(range.contains("2.0.0"));
        assertTrue(range.contains("1.0.1"));
    }

    public static void testExactRange() {
        VersionRange range = VersionRange.parse("[1.2.3]");
        assertTrue(range.contains("1.2.3"));
        assertTrue(range.contains("1.2.3.0"));
        assertFalse(range.contains("1.2.4"));
    }

    public static void testCommaList() {
        VersionRange range = VersionRange.parse("[1.0,2.0),[3.0,4.0)");
        assertTrue(range.contains("1.5"));
        assertTrue(range.contains("3.1"));
        assertFalse(range.contains("2.5"));
    }

    public static void testInvalidRanges() {
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse(""));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse("1.0"));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse("[1.0,2.0"));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse("[2.0,1.0]"));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse("(1.0)"));
        assertThrows(IllegalArgumentException.class, () -> VersionRange.parse("[a,b]"));
    }
}
