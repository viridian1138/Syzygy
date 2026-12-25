# Syzygy

Syzygy is a pure-Java WebXR server for VR component development, in the spirit of
Eclipse and the Eclipse Workbench. It is invoked from OpenJDK and serves WebXR content
over a bound socket. It never binds to a native-code GUI framework.

This repository is at the **scaffolding stage** (Task 1). It establishes the module
layout, the JDK-only build, and the hand-written test harness. Feature modules are filled
in by later tasks.

## Requirements

- JDK 17 or newer (`javac`, `java`, `jar` on the `PATH`).
- Nothing else. There is **no Maven, Gradle, JUnit, or download step**.

## Layout

```
syzygy-core/           shared API (global properties, usage registry, plugin APIs)
syzygy-voyager/        Voyager plugin loader
syzygy-app/            application entry point (org.syzygy.app.Syzygy)
test-support/          minimal test harness (Assert, TestRunner)
plugins/
  socketservices/      socket + HTTPS server plugin
  axt/                 Another WebXR Toolkit (THREE.js) plugin
  wnf/                 WebXR Node Framework plugin
  workverse/           WorkVerse plugin
  examples/            example Virtual Rooms and Virtual Tools (added later)
```

A **module** is any directory containing `src/main/java`. Plugin modules keep their
descriptor at `src/main/plugin/plugin.json` and resources at `src/main/resources`.

## Build, test, run

```sh
./build.sh          # compile every module into build/classes/<module>
./test.sh           # build, compile tests, run the hand-written TestRunner
./run.sh            # launch Syzygy (banner at scaffolding stage)
./build-plugins.sh  # build plugins into plugins-runtime/<pluginId>/
```

### Tests

Tests are plain Java classes under a module's `src/test/java`, named `*Test`, with
`public static void test*()` methods. They use `org.syzygy.test.Assert` and are executed by
`org.syzygy.test.TestRunner`, which prints `PASS`/`FAIL` lines and exits non-zero on
failure. There is no third-party test framework.

## License

GNU General Public License v3. See `LICENSE`. Every source file carries the GPL header.
