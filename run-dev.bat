@echo off
setlocal EnableExtensions

set "JAVA_TOOL_OPTIONS="
set "_JAVA_OPTIONS="
set "JAVA_HOME=C:\Users\muhammada27\Documents\SM_TOOLS\java\jdk-21"

if not exist "target\app.jar" (
    echo [INFO] target\app.jar belum ditemukan. Menjalankan build terlebih dahulu...
    call "%~dp0build.bat"
    if errorlevel 1 exit /b 1
)

if exist "%JAVA_HOME%\bin\java.exe" (
    "%JAVA_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -jar "target\app.jar"
) else (
    java.exe -Dfile.encoding=UTF-8 -jar "target\app.jar"
)

endlocal