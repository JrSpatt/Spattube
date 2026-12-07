@echo off
setlocal DisableDelayedExpansion
if "%~1"=="" goto release
if "%~2"=="" goto usage
if not "%~4"=="" goto usage
if not "%~3"=="" if /i not "%~3"=="--dry-run" goto usage
where.exe git.exe >nul 2>&1 || (echo Git for Windows is required. & exit /b 1)
if not exist "%~dp0packaging\deploy.ps1" (echo Extract the complete Spattube source ZIP first. & exit /b 1)
if /i "%~3"=="--dry-run" goto dryrun
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0packaging\deploy.ps1" -Repository "%~1" -VersionTag "%~2"
exit /b %ERRORLEVEL%
:dryrun
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0packaging\deploy.ps1" -Repository "%~1" -VersionTag "%~2" -Mode DryRun
exit /b %ERRORLEVEL%
:usage
echo Usage: deploy.cmd "https://github.com/OWNER/REPO.git" "v2.4.1" [--dry-run]
exit /b 2

:release
set "REPO=https://github.com/JrSpatt/Spattube.git"
set "TAG=v2.4.1"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0packaging\deploy.ps1" -Repository "%REPO%" -VersionTag "%TAG%" -Mode DryRun
if errorlevel 1 goto failed
choice /C YN /M "Send v2.4.1 to GitHub and start the release build"
if not "%ERRORLEVEL%"=="1" exit /b 1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0packaging\deploy.ps1" -Repository "%REPO%" -VersionTag "%TAG%"
if errorlevel 1 goto failed
pause
exit /b 0
:failed
echo Release stopped. Review the message above.
pause
exit /b 1
