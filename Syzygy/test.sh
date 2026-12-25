#!/bin/sh
#
# test.sh - build, compile the hand-written tests, and run them via TestRunner.
#
# Tests are hand-written (no third-party framework). Test classes live under src/test/java, are named *Test, and expose
# public static void test*() methods that use org.syzygy.test.Assert.
#
set -eu

ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
cd "$ROOT"

"$ROOT/build.sh"

OUT="$ROOT/build/test-classes"
rm -rf "$OUT"
mkdir -p "$OUT"

# Copy test resources to the test class root so they load via getResource("/...").
for res in $(find . -type d -path '*/src/test/resources' | sort); do
    cp -R "$res/." "$OUT/"
done

# Collect all test sources.
TEST_SOURCES=""
for src in $(find . -type d -path '*/src/test/java' | sort); do
    for file in $(find "$src" -name '*.java' | sort); do
        TEST_SOURCES="$TEST_SOURCES $file"
    done
done

# Classpath: every compiled module (including test-support and plugin modules).
CP=""
for src in $(find . -type d -path '*/src/main/java' | sort); do
    module=${src#./}
    module=${module%/src/main/java}
    dir="$ROOT/build/classes/$module"
    if [ -d "$dir" ]; then
        CP="$CP:$dir"
    fi
done
CP=${CP#:}

if [ -n "${TEST_SOURCES# }" ]; then
    # shellcheck disable=SC2086
    javac -encoding UTF-8 -Xlint:all -cp "$CP" -d "$OUT" $TEST_SOURCES
fi

java -cp "$OUT:$CP" org.syzygy.test.TestRunner "$OUT"
