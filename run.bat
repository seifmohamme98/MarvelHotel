@echo off
REM Runs the interactive console app on Windows (SQLite storage by default).
if not exist out call build.bat
java -cp "out;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\slf4j-nop.jar" com.marvelhotel.Main %*
