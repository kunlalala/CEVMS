@echo off
REM Compile all sources into the out folder and run Main from the project root.
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp out Main
