@echo off
title Nafees Ullah Home Library
cd /d "%~dp0"
java -cp out library.HomeLibraryApp
if %errorlevel% neq 0 (
    echo.
    echo App closed with error code: %errorlevel%
    echo Screenshot any error above and share it for help.
    pause
)
