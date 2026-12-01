@echo off
REM Compiles (if needed) and runs the JUnit 5 unit tests on Windows.
if not exist test-out call build.bat
java -jar lib\junit-platform-console-standalone.jar execute -cp "out;test-out;lib\sqlite-jdbc.jar;lib\slf4j-api.jar;lib\slf4j-nop.jar" --scan-classpath test-out --details=tree
