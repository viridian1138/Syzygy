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

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertNull;
import static org.syzygy.test.Assert.assertThrows;

/**
 * Tests for {@link GlobalProperties}.
 */
public final class GlobalPropertiesTest {

    private GlobalPropertiesTest() {
        // static test methods only
    }

    public static void testSetAndGetPort() {
        GlobalProperties properties = GlobalProperties.getInstance();
        properties.clear();
        try {
            properties.setPort(8080);
            assertEquals(8080, properties.getPort());
            assertEquals("8080", properties.get(GlobalProperties.PORT_KEY));
        } finally {
            properties.clear();
        }
    }

    public static void testRejectsBlankKey() {
        GlobalProperties properties = GlobalProperties.getInstance();
        properties.clear();
        try {
            assertThrows(IllegalArgumentException.class, () -> properties.get(" "));
            assertThrows(IllegalArgumentException.class, () -> properties.get(""));
            assertThrows(IllegalArgumentException.class, () -> properties.get(null));
            assertThrows(IllegalArgumentException.class, () -> properties.set("  ", "x"));
        } finally {
            properties.clear();
        }
    }

    public static void testRejectsNonPositivePort() {
        GlobalProperties properties = GlobalProperties.getInstance();
        properties.clear();
        try {
            assertThrows(IllegalArgumentException.class, () -> properties.setPort(0));
            assertThrows(IllegalArgumentException.class, () -> properties.setPort(-1));
        } finally {
            properties.clear();
        }
    }

    public static void testGetReturnsNullWhenMissing() {
        GlobalProperties properties = GlobalProperties.getInstance();
        properties.clear();
        try {
            assertNull(properties.get("missing"));
        } finally {
            properties.clear();
        }
    }
}
