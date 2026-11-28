@echo off
setlocal
cd /d "%~dp0android"
if exist gradlew.bat (call gradlew.bat :app:assembleDebug) else (call gradle :app:assembleDebug)
if errorlevel 1 exit /b 1
if not exist ..\release mkdir ..\release
copy /y app\build\outputs\apk\debug\app-debug.apk ..\release\MouseLite.apk || exit /b 1
echo Built debug APK: %CD%\..\release\MouseLite.apk
