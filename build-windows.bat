@echo off
setlocal
cd /d "%~dp0"
where cmake >nul 2>&1 || (echo Install Visual Studio 2022 with Desktop development with C++ and CMake tools. & exit /b 1)
cmake -S windows -B build-windows -G "Visual Studio 17 2022" -A x64 || exit /b 1
cmake --build build-windows --config Release || exit /b 1
if not exist release mkdir release
copy /y build-windows\Release\MouseLite.exe release\MouseLite.exe || exit /b 1
echo Built %CD%\release\MouseLite.exe
