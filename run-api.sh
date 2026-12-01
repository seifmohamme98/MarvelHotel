#!/usr/bin/env bash
# Runs the REST API on port 8080 (or the port you pass: ./run-api.sh 9090).
# Point the Postman collection in postman/ at it.
set -e
cd "$(dirname "$0")"
[ -d out ] || ./build.sh
PORT="${1:-8080}"
exec java -cp "out:lib/sqlite-jdbc.jar:lib/slf4j-api.jar:lib/slf4j-nop.jar" com.marvelhotel.Main --api "$PORT"
