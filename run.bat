@echo off
rem GotIt one-click build
rem   run.bat           build only
rem   run.bat install   build + install + launch
setlocal
set ROOT=%~dp0

if "%JAVA_HOME%"=="" set JAVA_HOME=%USERPROFILE%\.workbuddy\binaries\jdk17\jdk-17.0.2
if "%ANDROID_HOME%"=="" set ANDROID_HOME=%USERPROFILE%\.workbuddy\binaries\android-sdk
set ANDROID_SDK_ROOT=%ANDROID_HOME%

if not exist "%ROOT%local.properties" echo sdk.dir=%ANDROID_HOME%> "%ROOT%local.properties"

set MODE=%1
if "%MODE%"=="" set MODE=build

call "%ROOT%gradlew.bat" :app:assembleDebug
if errorlevel 1 exit /b 1

echo.
echo APK: %ROOT%app\build\outputs\apk\debug\app-debug.apk

if /I "%MODE%"=="install" (
  "%ANDROID_HOME%\platform-tools\adb.exe" install -r "%ROOT%app\build\outputs\apk\debug\app-debug.apk"
  "%ANDROID_HOME%\platform-tools\adb.exe" shell am start -n com.gotit.app/.MainActivity
  echo Done.
)
endlocal
