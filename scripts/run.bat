@echo off
setlocal
set "APP_DIR=%~dp0"
if exist "%APP_DIR%jre\bin\javaw.exe" (
    start "" "%APP_DIR%jre\bin\javaw.exe" -Dfile.encoding=UTF-8 -jar "%APP_DIR%app.jar"
) else (
    start "" javaw.exe -Dfile.encoding=UTF-8 -jar "%APP_DIR%app.jar"
)
endlocal