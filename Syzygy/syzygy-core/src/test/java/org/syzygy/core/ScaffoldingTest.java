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
import static org.syzygy.test.Assert.assertNotNull;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

/**
 * Scaffolding smoke tests for the core module and harness.
 */
public final class ScaffoldingTest {

    private ScaffoldingTest() {
        // static test methods only
    }

    public static void testVersionConstant() {
        assertEquals("0.1.0", CoreModule.VERSION);
    }

    public static void testModuleName() {
        assertEquals("syzygy-core", CoreModule.NAME);
    }

    public static void testApplicationClassPresent() throws Exception {
        Class<?> app = Class.forName("org.syzygy.app.Syzygy");
        assertNotNull(app);
        assertNotNull(app.getMethod("main", String[].class));
    }

    public static void testAssertThrowsHelper() {
        assertThrows(IllegalArgumentException.class,
                () -> {
                    throw new IllegalArgumentException("expected");
                });
        assertTrue(true, "harness is alive");
    }
}
