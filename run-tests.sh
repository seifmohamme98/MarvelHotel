#!/usr/bin/env bash
# Compiles (if needed) and runs the JUnit 5 unit tests.
set -e
cd "$(dirname "$0")"
[ -d test-out ] || ./build.sh
exec java -jar lib/junit-platform-console-standalone.jar execute \
    -cp "out:test-out:lib/sqlite-jdbc.jar:lib/slf4j-api.jar:lib/slf4j-nop.jar" \
    --scan-classpath test-out --details=tree
