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

package org.syzygy.app;

import static org.syzygy.test.Assert.assertEquals;
import static org.syzygy.test.Assert.assertThrows;
import static org.syzygy.test.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Tests for Syzygy launcher argument parsing and process behavior.
 */
public final class SyzygyLauncherTest {

    private SyzygyLauncherTest() {
        // static test methods only
    }

    public static void testParsePortValid() {
        assertEquals(8080, Syzygy.parsePort(new String[] {"8080"}));
        assertEquals(1, Syzygy.parsePort("1"));
        assertEquals(65535, Syzygy.parsePort("65535"));
    }

    public static void testParsePortRejectsInvalid() {
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort(new String[] {}));
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort(new String[] {"a", "b"}));
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort("abc"));
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort("70000"));
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort("0"));
        assertThrows(IllegalArgumentException.class, () -> Syzygy.parsePort("-1"));
    }

    public static void testProcessValidPort() throws Exception {
        Result result = runApp("8080");
        assertEquals(0, result.exitCode, "stdout=" + result.stdout + " stderr=" + result.stderr);
        assertTrue(result.stdout.contains("Syzygy starting on port 8080"),
                "stdout was: " + result.stdout);
    }

    public static void testProcessNoArgs() throws Exception {
        Result result = runApp();
        assertEquals(2, result.exitCode, "stdout=" + result.stdout + " stderr=" + result.stderr);
        assertTrue(result.stderr.contains("Usage: Syzygy <port>"),
                "stderr was: " + result.stderr);
    }

    public static void testProcessOutOfRange() throws Exception {
        Result result = runApp("70000");
        assertEquals(2, result.exitCode, "stdout=" + result.stdout + " stderr=" + result.stderr);
        assertTrue(result.stderr.contains("Usage: Syzygy <port>"),
                "stderr was: " + result.stderr);
    }

    private static Result runApp(String... args) throws Exception {
        Path root = projectRoot();
        Path classes = root.resolve("build").resolve("classes");
        if (!Files.isDirectory(classes)) {
            throw new IllegalStateException("Compiled classes not found. Run ./build.sh first.");
        }

        List<String> command = new ArrayList<>();
        command.add(findJava().toString());
        command.add("-cp");
        command.add(classpath(classes));
        command.add("org.syzygy.app.Syzygy");
        for (String arg : args) {
            command.add(arg);
        }

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(root.toFile());
        // Isolate launcher test from source plugins-runtime in the working tree.
        builder.environment().put("SYZYGY_PLUGINS_DIR", root.resolve("build").resolve("no-plugins").toString());
        Process process = builder.start();
        byte[] stdout = readAll(process.getInputStream());
        byte[] stderr = readAll(process.getErrorStream());
        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new AssertionError("Syzygy process timed out");
        }
        return new Result(process.exitValue(),
                new String(stdout, StandardCharsets.UTF_8),
                new String(stderr, StandardCharsets.UTF_8));
    }

    private static String classpath(Path classes) throws IOException {
        List<String> parts = new ArrayList<>();
        try (var stream = Files.list(classes)) {
            stream.filter(Files::isDirectory)
                    .sorted()
                    .forEach(p -> parts.add(p.toString()));
        }
        return String.join(java.io.File.pathSeparator, parts);
    }

    private static Path projectRoot() {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        if (Files.exists(cwd.resolve("build.sh")) && Files.exists(cwd.resolve("syzygy-app"))) {
            return cwd;
        }
        Path build = cwd.resolve("build");
        if (Files.exists(build.resolve("build.sh")) && Files.exists(build.resolve("syzygy-app"))) {
            return build;
        }
        throw new IllegalStateException("Cannot locate project root from " + cwd);
    }

    private static Path findJava() {
        String javaHome = System.getProperty("java.home");
        if (javaHome != null && !javaHome.isBlank()) {
            Path java = Paths.get(javaHome, "bin", "java");
            if (Files.isExecutable(java)) {
                return java;
            }
        }
        return Paths.get("java");
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static final class Result {
        final int exitCode;
        final String stdout;
        final String stderr;

        Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }
    }
}
