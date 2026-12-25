#!/bin/sh
#
# build.sh - compile all Syzygy modules with the JDK only (javac).
#
# Modules are discovered as any directory containing src/main/java. Each module is
# compiled into build/classes/<module>. Only the JDK is used (no third-party build tool).
#
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$ROOT"

# Path to the javac executable. Set JAVAC in the environment or edit this value
# when javac is not on PATH (for example, when the JDK is installed under /var/lib).
JAVAC=${JAVAC:-javac}
if ! command -v "$JAVAC" >/dev/null 2>&1 && [ ! -x "$JAVAC" ]; then
    found=$(find /vsr/lib /var/lib -type f -name javac -path '*/bin/javac' 2>/dev/null | head -n 1 || true)
    if [ -n "$found" ]; then
        JAVAC=$found
    fi
fi

OUT="$ROOT/build/classes"

# Discover modules: any directory containing src/main/java.
MODULES=""
for src in $(find . -type d -path '*/src/main/java' | sort); do
    module=${src#./}
    module=${module%/src/main/java}
    MODULES="$MODULES $module"
done

if [ -z "${MODULES# }" ]; then
    echo "build: no modules found" >&2
    exit 1
fi

rm -rf "$OUT"
mkdir -p "$OUT"

# Pre-create output directories and build the compile classpath.
CP=""
for module in $MODULES; do
    mkdir -p "$OUT/$module"
    CP="$CP:$OUT/$module"
done
CP=${CP#:}

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT INT TERM

compile_module() {
    module=$1
    src="./$module/src/main/java"
    log="$TMP/$(printf '%s' "$module" | tr '/' '_').log"
    files=$(find "$src" -name '*.java' | sort)
    if [ -z "$files" ]; then
        return 0
    fi
    # shellcheck disable=SC2086
    "$JAVAC" -encoding UTF-8 -Xlint:all -cp "$CP" -d "$OUT/$module" $files >"$log" 2>&1
}

# Iterate until every module compiles (handles inter-module dependencies regardless
# of discovery order). A pass that makes no progress means a real compile failure.
remaining=$MODULES
while [ -n "${remaining# }" ]; do
    progressed=0
    next=""
    for module in $remaining; do
        if compile_module "$module"; then
            progressed=1
            echo "build: compiled $module"
        else
            next="$next $module"
        fi
    done
    remaining=$next
    [ -z "${remaining# }" ] && break
    if [ "$progressed" -eq 0 ]; then
        for module in $remaining; do
            echo "=== errors compiling $module ===" >&2
            cat "$TMP/$(printf '%s' "$module" | tr '/' '_').log" >&2
        done
        echo "build: FAILED" >&2
        exit 1
    fi
done

# Copy module resources onto each module's classpath output.
for res in $(find . -type d -path '*/src/main/resources' | sort); do
    module=${res#./}
    module=${module%/src/main/resources}
    cp -R "$res/." "$OUT/$module/"
done

echo "build: OK ($(printf '%s\n' $MODULES | wc -w | tr -d ' ') module(s))"
