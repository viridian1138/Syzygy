#!/bin/sh
#
# build-plugins.sh - build plugins and assemble plugins-runtime/<pluginId>/.
#
# Each plugin module keeps its descriptor at src/main/plugin/plugin.json. This script
# compiles everything, packages each plugin jar, and copies the descriptor next to it so
# Voyager can discover it. Only the JDK is used (no third-party build tool).
#
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$ROOT"

# Path to the jar executable. Set JAR in the environment or edit this value
# when jar is not on PATH (for example, when the JDK is installed under /var/lib).
JAR=${JAR:-jar}
if ! command -v "$JAR" >/dev/null 2>&1 && [ ! -x "$JAR" ]; then
    found=$(find /vsr/lib /var/lib -type f -name jar -path '*/bin/jar' 2>/dev/null | head -n 1 || true)
    if [ -n "$found" ]; then
        JAR=$found
    fi
fi

"$ROOT/build.sh"

RUNTIME="$ROOT/plugins-runtime"
rm -rf "$RUNTIME"
mkdir -p "$RUNTIME"

count=0
for descriptor in $(find syzygy-core plugins -type f -path '*/src/main/plugin/plugin.json' | sort); do
    module_dir=${descriptor%/src/main/plugin/plugin.json}
    id=$(sed -n 's/.*"id"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' "$descriptor" | head -n 1)
    if [ -z "$id" ]; then
        echo "build-plugins: no id found in $descriptor" >&2
        exit 1
    fi
    classes="$ROOT/build/classes/$module_dir"
    if [ ! -d "$classes" ]; then
        echo "build-plugins: missing compiled classes for $module_dir" >&2
        exit 1
    fi
    dest="$RUNTIME/$id"
    mkdir -p "$dest"
    ( cd "$classes" && "$JAR" --create --file "$dest/$id.jar" . )
    cp "$descriptor" "$dest/plugin.json"
    resources="$module_dir/src/main/resources"
    if [ -d "$resources" ]; then
        cp -R "$resources/." "$dest/"
    fi
    echo "build-plugins: assembled $id"
    count=$((count + 1))
done

if [ "$count" -eq 0 ]; then
    echo "build-plugins: no plugin descriptors found" >&2
    exit 1
fi

echo "build-plugins: OK ($count plugin(s))"
