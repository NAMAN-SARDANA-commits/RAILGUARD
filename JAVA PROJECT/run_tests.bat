@echo off
echo ===================================================
echo   RAILGUARD - Running Verification Test Suite
echo ===================================================

if not exist bin mkdir bin
javac -d bin src\railguard\*.java

echo.
echo Running 17 Core Specification & Invariant Tests...
java -cp bin railguard.RailGuardTest

echo.
echo Running Built-in HTTP Server Integration Tests...
java -cp bin railguard.RailGuardHttpTest

pause
