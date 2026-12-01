#!/usr/bin/env bash
# Compiles the app and the unit tests into out/ and test-out/.
# Uses javac when a JDK is installed, otherwise the bundled ECJ compiler.
set -e
cd "$(dirname "$0")"
mkdir -p out test-out

CP="lib/sqlite-jdbc.jar:lib/slf4j-api.jar"
TEST_CP="out:$CP:lib/junit-platform-console-standalone.jar"

if command -v javac >/dev/null 2>&1; then
    echo "Using javac: $(javac -version 2>&1)"
    javac -cp "$CP" -d out $(find src -name '*.java')
    javac -cp "$TEST_CP" -d test-out $(find test -name '*.java')
else
    echo "javac not found, using the bundled ECJ compiler (java -jar lib/ecj.jar)"
    java -jar lib/ecj.jar -11 -nowarn -cp "$CP" -d out $(find src -name '*.java')
    java -jar lib/ecj.jar -11 -nowarn -cp "$TEST_CP" -d test-out $(find test -name '*.java')
fi
echo "Build OK. Run ./run.sh (console), ./run-api.sh (REST API) or ./run-tests.sh (unit tests)."
