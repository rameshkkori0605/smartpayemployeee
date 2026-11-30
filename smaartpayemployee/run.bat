@echo off
title Employee Payroll Management System
echo ==================================================================
echo   Starting PayMaster - Employee Payroll Management System (Java)
echo ==================================================================

set "JDK_BIN=C:\Users\ullas\.antigravity-ide\extensions\redhat.java-1.58.0-win32-x64\jre\25.0.4.1-win32-x86_64\bin"

if not exist "%JDK_BIN%\java.exe" (
    echo Java was not found in Antigravity directory, falling back to system PATH...
    set "JAVA_CMD=java"
) else (
    set "JAVA_CMD=%JDK_BIN%\java.exe"
)

echo Compiling Java source files...
if not exist "bin" mkdir "bin"
"%JDK_BIN%\javac.exe" -d bin -encoding UTF-8 src\main\java\com\example\payroll\PayrollAppServer.java src\main\java\com\example\payroll\*\*.java

echo Starting Web Server on http://localhost:8080 ...
"%JAVA_CMD%" -cp bin com.example.payroll.PayrollAppServer

pause
