@echo off
title HomeLibraryApp - Compile
echo ================================================================
echo   Nafees Ullah Home Library v2.1.3  -  Build Script
echo ================================================================
echo.
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo ERROR: Java not found. Install JDK 17+ from adoptium.net
    pause & exit /b 1
)
if not exist out mkdir out
echo Compiling all source files...
javac -encoding UTF-8 -d out ^
    src\library\models\*.java ^
    src\library\services\*.java ^
    src\library\utils\*.java ^
    src\library\dialogs\*.java ^
    src\library\panels\*.java ^
    src\library\ui\*.java ^
    src\library\HomeLibraryApp.java
if %errorlevel% neq 0 (
    echo.
    echo ERROR: Compilation failed.
    pause & exit /b 1
)
echo.
echo ================================================================
echo   Compiled successfully!  Run:  run.bat
echo ================================================================
pause
