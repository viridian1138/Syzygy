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

package org.syzygy.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Hand-written test runner.
 *
 * <p>Scans a compiled test-classes directory for classes whose simple name ends in
 * {@code Test}, loads them, and invokes every {@code public static void} method whose
 * name starts with {@code test} and that takes no parameters. Prints a PASS/FAIL line per
 * test and a summary, then exits with status 1 if any test failed.</p>
 */
public final class TestRunner {

    private TestRunner() {
        // utility class
    }

    /**
     * Runs the tests.
     *
     * @param args optional first argument: the test-classes directory to scan
     * @throws Exception if the directory cannot be scanned
     */
    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args.length > 0 ? args[0] : "build/test-classes");
        if (!Files.isDirectory(root)) {
            System.err.println("TestRunner: not a directory: " + root);
            System.exit(2);
        }

        List<Path> classFiles;
        try (Stream<Path> stream = Files.walk(root)) {
            classFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith("Test.class"))
                    .filter(p -> !p.getFileName().toString().contains("$"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
        }

        int passed = 0;
        int failed = 0;
        List<String> failures = new ArrayList<>();

        for (Path classFile : classFiles) {
            String relative = root.relativize(classFile).toString();
            String className = relative
                    .substring(0, relative.length() - ".class".length())
                    .replace('/', '.')
                    .replace('\\', '.');

            Class<?> testClass;
            try {
                testClass = Class.forName(className);
            } catch (Throwable loadError) {
                failed++;
                failures.add(className + " (load): " + loadError);
                System.out.println("FAIL " + className + " (load): " + loadError);
                continue;
            }

            List<Method> tests = new ArrayList<>();
            for (Method method : testClass.getDeclaredMethods()) {
                if (method.getName().startsWith("test")
                        && Modifier.isStatic(method.getModifiers())
                        && method.getParameterCount() == 0) {
                    tests.add(method);
                }
            }
            tests.sort(Comparator.comparing(Method::getName));

            for (Method method : tests) {
                String id = className + "." + method.getName();
                try {
                    method.setAccessible(true);
                    method.invoke(null);
                    passed++;
                    System.out.println("PASS " + id);
                } catch (InvocationTargetException e) {
                    failed++;
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    failures.add(id + ": " + cause);
                    System.out.println("FAIL " + id + ": " + cause);
                } catch (Throwable t) {
                    failed++;
                    failures.add(id + ": " + t);
                    System.out.println("FAIL " + id + ": " + t);
                }
            }
        }

        System.out.println();
        System.out.println("Tests run: " + (passed + failed)
                + ", passed: " + passed + ", failed: " + failed);

        if (failed > 0) {
            System.out.println();
            System.out.println("Failures:");
            for (String failure : failures) {
                System.out.println("  - " + failure);
            }
            System.exit(1);
        }
    }
}
