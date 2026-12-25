/*
 * Syzygy - WebXR component development environment.
 * Copyright (C) 2026 The Syzygy Project
 */
package org.syzygy.axt;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class AxtServiceTest {
    private AxtServiceTest() {}

    public static void testSceneScriptDeterministicAndUsesThreeImport() {
        AxtServiceImpl svc = new AxtServiceImpl();
        String a = svc.getSceneScript();
        String b = svc.getSceneScript();
        assertEquals(a, b);
        assertTrue(a.contains("import * as THREE from \"/axt/three.module.js\";"), a);
        assertTrue(a.contains("import { AXT } from \"/axt/axt-runtime.js\";"), a);
        assertTrue(a.contains("createDefaultScene"), a);
    }

    public static void testRuntimeScriptExposesAxtAndImportsThree() {
        String runtime = new AxtServiceImpl().getRuntimeScript();
        assertTrue(runtime.contains("import * as THREE from \"/axt/three.module.js\";"), runtime);
        assertTrue(runtime.contains("globalThis.AXT = AXT;"), runtime);
        assertTrue(runtime.contains("export { AXT, THREE };"), runtime);
    }

    public static void testBundledThreeContainsRevision() throws Exception {
        try (InputStream in = ThreeModuleContributor.class.getResourceAsStream("/three.module.js")) {
            assertTrue(in != null, "missing three.module.js resource");
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(text.contains("REVISION"), "expected REVISION in three.module.js");
        }
    }
}
