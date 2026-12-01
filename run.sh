#!/usr/bin/env bash
# Runs the interactive console app (SQLite storage by default).
# ./run.sh --storage csv   uses plain CSV files instead of the database.
set -e
cd "$(dirname "$0")"
[ -d out ] || ./build.sh
exec java -cp "out:lib/sqlite-jdbc.jar:lib/slf4j-api.jar:lib/slf4j-nop.jar" com.marvelhotel.Main "$@"
