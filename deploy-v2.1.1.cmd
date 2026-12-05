@echo off
setlocal DisableDelayedExpansion
set "REPO=https://github.com/JrSpatt/Spattube.git"
set "TAG=v2.1.1"
call "%~dp0deploy.cmd" "%REPO%" "%TAG%" --dry-run
if errorlevel 1 exit /b 1
choice /C YN /M "Push main and %TAG% to GitHub and start release builds?"
if not "%ERRORLEVEL%"=="1" exit /b 1
call "%~dp0deploy.cmd" "%REPO%" "%TAG%"
exit /b %ERRORLEVEL%
