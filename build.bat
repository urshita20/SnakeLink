@echo off
REM ===== SnakeLink: build the runnable JAR and the Windows .exe installer =====
REM Run this on a WINDOWS computer with JDK 17+ and WiX Toolset 3 installed.
setlocal
cd /d "%~dp0"

echo === Step 1: compiling ===
if exist out rmdir /s /q out
if exist dist rmdir /s /q dist
if exist installer rmdir /s /q installer
mkdir out
mkdir dist
javac -d out *.java
if errorlevel 1 goto :error

echo === Step 2: creating SnakeLink.jar ===
echo Main-Class: Main> manifest.txt
jar cfm dist\SnakeLink.jar manifest.txt -C out .
if errorlevel 1 goto :error

echo === Step 3: building the Windows installer (.exe) ===
jpackage --type exe --name SnakeLink --app-version 1.0 --vendor "Urshita Madaan" --description "LAN Multiplayer Snake" --input dist --main-jar SnakeLink.jar --main-class Main --icon icon.ico --win-menu --win-shortcut --win-dir-chooser --dest installer
if errorlevel 1 goto :error

echo.
echo DONE! Your installer is in the "installer" folder: SnakeLink-1.0.exe
goto :end

:error
echo.
echo BUILD FAILED - read the message above.

:end
pause
