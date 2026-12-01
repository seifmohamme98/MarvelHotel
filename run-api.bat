@echo off
REM Runs the REST API on port 8080 (pass another port as the first argument).
if not exist out call build.bat
set PORT=%1
if "%PORT%"=="" set PORT=8080
java -cp "out;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\slf4j-nop.jar" com.marvelhotel.Main --api %PORT%
