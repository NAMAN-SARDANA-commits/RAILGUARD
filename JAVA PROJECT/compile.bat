@echo off
echo ===================================================
echo   RAILGUARD - Compiling Core Java Source Files
echo ===================================================

if not exist bin mkdir bin

javac -d bin src\railguard\*.java

if %ERRORLEVEL% equ 0 (
    echo [SUCCESS] All classes compiled successfully into bin\
) else (
    echo [ERROR] Compilation failed. Please check your JDK installation.
)
pause
