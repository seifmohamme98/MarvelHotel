@echo off
REM Compiles the app and unit tests. Uses javac if a JDK is installed,
REM otherwise the bundled ECJ compiler (needs any Java 11+ runtime).
if not exist out mkdir out
if not exist test-out mkdir test-out
dir /s /b src\*.java > sources.txt
dir /s /b test\*.java > tests.txt
where javac >nul 2>nul
if %errorlevel%==0 (
    echo Using javac
    javac -cp "lib\sqlite-jdbc.jar;lib\slf4j-api.jar" -d out @sources.txt
    javac -cp "out;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\junit-platform-console-standalone.jar" -d test-out @tests.txt
) else (
    echo javac not found, using bundled ECJ compiler
    java -jar lib\ecj.jar -11 -nowarn -cp "lib\sqlite-jdbc.jar;lib\slf4j-api.jar" -d out @sources.txt
    java -jar lib\ecj.jar -11 -nowarn -cp "out;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\junit-platform-console-standalone.jar" -d test-out @tests.txt
)
del sources.txt tests.txt 2>nul
echo Build OK.
