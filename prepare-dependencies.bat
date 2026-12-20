@echo off
setlocal EnableExtensions EnableDelayedExpansion

where git >nul 2>nul
if errorlevel 1 (
  echo ERROR: Git is required. Install Git for Windows and run this script again.
  exit /b 1
)

call :clone_and_pin https://github.com/AmakerGame/SharedModulesF.git SharedModules 4307bd0c20928bd4c0820c7a45fbfb73ee92a248 || exit /b 1
call :clone_and_pin https://github.com/AmakerGame/MediaServiceCoreF.git MediaServiceCore 8532d6844d2d85dd2fc356676ca17e6dc5e06ead || exit /b 1
call :clone_and_pin https://github.com/AmakerGame/youtubeapiandroid.git youtubeapiandroid 7e5ad6488e9f7c16e75c41399613d375f729dff4 || exit /b 1

echo.
echo Dependencies are ready. Open this folder in Android Studio and sync Gradle.
exit /b 0

:clone_and_pin
if exist "%~2" goto validate_existing
goto clone

:validate_existing
git -C "%~2" rev-parse --git-dir >nul 2>nul
if errorlevel 1 (
  set "HAS_CONTENT="
  for /f "delims=" %%G in ('dir /b "%~2" 2^>nul') do set "HAS_CONTENT=1"
  if not defined HAS_CONTENT (
    rmdir "%~2" 2>nul
    if errorlevel 1 exit /b 1
    goto clone
  )
  echo ERROR: "%~2" exists but is not an empty directory or Git repository. Rename it and rerun this script.
  exit /b 1
)
set "REMOTE_URL="
for /f "delims=" %%G in ('git -C "%~2" remote get-url origin 2^>nul') do set "REMOTE_URL=%%G"
if /I not "!REMOTE_URL!"=="%~1" (
  echo ERROR: "%~2" has unexpected origin "!REMOTE_URL!".
  exit /b 1
)
goto checkout

:clone
echo Cloning %~2 ...
git clone --no-checkout "%~1" "%~2"
if errorlevel 1 exit /b 1

:checkout
echo Pinning %~2 to %~3 ...
git -C "%~2" fetch origin "%~3"
if errorlevel 1 exit /b 1
git -C "%~2" checkout --detach "%~3"
if errorlevel 1 exit /b 1
exit /b 0
