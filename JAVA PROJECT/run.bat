@echo off
echo ===================================================
echo   RAILGUARD - Railway Reservation System
echo   Starting Application & Web Dashboard
echo ===================================================

if not exist bin\railguard\Main.class (
    echo Compiling source files first...
    if not exist bin mkdir bin
    javac -d bin src\railguard\*.java
)

echo.
echo Launching RAILGUARD...
echo Open http://localhost:8080 in your browser.
echo.
java -cp bin railguard.Main
pause
