@echo off
REM Build script for TimerApp Android APK
REM Run from project root: D:\TImerApp\TimerApp-Android

echo ========================================
echo Building TimerApp APK
echo ========================================

REM Check for gradlew.bat
if not exist gradlew.bat (
    echo ERROR: gradlew.bat not found. Run from project root directory.
    exit /b 1
)

echo.
echo [1/4] Cleaning previous builds...
gradlew.bat clean
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Clean failed
    exit /b 1
)

echo.
echo [2/4] Building Debug APK...
gradlew.bat assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Debug build failed
    exit /b 1
)

echo.
echo [3/4] Building Release APK...
gradlew.bat assembleRelease
if %ERRORLEVEL% NEQ 0 (
    echo WARNING: Release build failed (may need signing config)
)

echo.
echo [4/4] Locating APKs...
echo.
echo Debug APK:
dir /b app\build\outputs\apk\debug\*.apk 2>nul
echo.
echo Release APK:
dir /b app\build\outputs\apk\release\*.apk 2>nul

echo.
echo ========================================
echo Build complete!
echo ========================================
echo.
echo To install on connected device:
echo   gradlew.bat installDebug
echo.
echo APK location:
echo   app\build\outputs\apk\debug\app-debug.apk
echo.

pause