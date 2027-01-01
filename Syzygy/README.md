# Syzygy

Syzygy is a pure-Java WebXR server for VR component development, in the spirit of
Eclipse and the Eclipse Workbench. It is invoked from OpenJDK and serves WebXR content
over a bound socket. It never binds to a native-code GUI framework.

Plugins are discovered and started by Voyager, a small Equinox analog with dependency
ordering, services, and a usage/extension registry. SocketServices owns the HTTPS socket
and routes HTTP content to contributors; AXT generates THREE.js WebXR scenes; WNF provides
a 3D node graph with interaction and AXT rendering; WorkVerse manages Virtual Rooms and
Virtual Tools contributed through usage points.

## Requirements

- JDK 17 or newer (`javac`, `java`, `jar` on the `PATH`).
- Nothing else. There is **no Maven, Gradle, JUnit, or download step**.

## Layout

```
syzygy-core/           shared API (global properties, JSON/plugin.json parser, usage registry,
                       plugin APIs, ErrorLogService / InMemoryErrorLogService)
syzygy-voyager/        plugin discovery, dependency graph, classloading, lifecycle, services
syzygy-app/            application entry point (org.syzygy.app.Syzygy)
test-support/          minimal test harness (Assert, TestRunner)
plugins/
  socketservices/      socket + HTTPS server and content usage point
  axt/                 Another WebXR Toolkit (THREE.js serving, scenes, widgets, accessibility)
  wnf/                 WebXR Node Framework (nodes, 3D interaction, persistence, AXT rendering)
  workverse/           WorkVerse (Virtual Room / Virtual Tool registries, teleport, scene)
  examples/
    room-java/         example.room.java  (room.java)
    room-pd/           example.room.pd    (room.pd)
    room-debug/        example.room.debug (room.debug)
    tool-errorlog/     example.tool.errorlog (tool.errorlog, 2D ERROR_LOG panel)
```

A **module** is any directory containing `src/main/java`. Plugin modules keep their
descriptor at `src/main/plugin/plugin.json` and resources at `src/main/resources`.
All example plugins declare `autoStart: true` and contribute usages to
`syzygy.workverse.virtualroom` or `syzygy.workverse.virtualtool`.

## Build, test, run

```sh
./build.sh          # compile every module into build/classes/<module>
./test.sh           # build, compile tests, run the hand-written TestRunner
./run.sh <port>     # launch Syzygy on <port>
./build-plugins.sh  # build plugins into plugins-runtime/<pluginId>/ (jar + plugin.json)
```

`run.sh` builds missing classes/runtime plugins automatically. Voyager reads plugins from
`syzygy.plugins.dir` (set by the launcher from `SYZYGY_PLUGINS_DIR`, `-Dsyzygy.plugins.dir`,
or the `plugins-runtime` / `plugins` directory). SocketServices requires a port and serves
HTTPS by default using the bundled keystore; `-Dsyzygy.http.plain=true` enables plain HTTP
for offline testing, and `-Dsyzygy.voyager.debug=true` prints startup details.

### HTTP endpoints

- `/workverse`, `/workverse/scene`, `/workverse/rooms`, `/workverse/tools`,
  `/workverse/event`, `/workverse/stop`, `/workverse/stop/confirm`
- `/axt/index.html`, `/axt/scene`, `/axt/animation`, `/axt/event`,
  `/axt/controller-update`, `/axt/three.module.js`, `/axt/axt-runtime.js`
- `/wnf/scene`, `/wnf/event`

Well-known usage points: `syzygy.socketservices.content`,
`syzygy.workverse.virtualroom`, and `syzygy.workverse.virtualtool`.
`org.syzygy.core.ErrorLogService.shared()` is a shared in-memory error log that tools
and other components can append to and read on demand.

### Controller interaction in WorkVerse

Both `/axt/index.html` and `/workverse` poll `/axt/controller-update`.
`AxtControllerInteraction` emits guarded incremental JS for every application context
registered with `addApplicationContext` (`artScene` by default, `workverse` by
`WorkVerseActivator`), so controller visuals (`controller0`/`controller1`), pick rays
(`pickRay0`/`pickRay1`), and button/hover states address `tmpObj.artScene.*` or
`tmpObj.workverse.*` without affecting the other page. `WorkVerseServiceImpl.assembleScene()`
emits the `AxtControllerRig` widgets into the WorkVerse scene alongside
`workverseTeleport`; `WorkVerseControllerHandler` turns a controller `click` on
`workverseTeleport` into `WorkVerseService.teleport(WorkVerseService.TELEPORT_ROOM_ID)`,
and `/workverse` reloads when `/workverse/rooms` reports the new current room.

### Tests

Tests are plain Java classes under a module's `src/test/java`, named `*Test`, with
`public static void test*()` methods. They use `org.syzygy.test.Assert` and are executed by
`org.syzygy.test.TestRunner`, which prints `PASS`/`FAIL` lines and exits non-zero on
failure. There is no third-party test framework, and all tests run offline.

## License

GNU General Public License v3. See `LICENSE`. Every source file carries the GPL header.
