#!/bin/sh
#
# run.sh - launch Syzygy with the JDK only.
#
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$ROOT"

# Path to the JRE java executable. Set JAVA in the environment or edit this value
# when java is not on PATH (for example, when the JRE is installed under /var/lib).
JAVA=${JAVA:-java}
if ! command -v "$JAVA" >/dev/null 2>&1 && [ ! -x "$JAVA" ]; then
    found=$(find /var/lib -type f -name java -path '*/bin/java' 2>/dev/null | head -n 1 || true)
    if [ -n "$found" ]; then
        JAVA=$found
    fi
fi

if [ ! -d "$ROOT/build/classes" ]; then
    "$ROOT/build.sh"
fi

# Assemble runnable plugin layout (plugins-runtime/<id>/plugin.json + jar) when missing.
if [ ! -d "$ROOT/plugins-runtime" ] || [ ! -f "$ROOT/plugins-runtime/syzygy.core/plugin.json" ]; then
    "$ROOT/build-plugins.sh"
fi

CP=""
for dir in "$ROOT"/build/classes/*/ "$ROOT"/build/classes/plugins/*/; do
    if [ -d "$dir" ]; then
        CP="$CP:${dir%/}"
    fi
done
CP=${CP#:}

exec "$JAVA" -cp "$CP" org.syzygy.app.Syzygy "$@"
