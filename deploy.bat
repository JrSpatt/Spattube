@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "archive=%~dp0Spattube-Kaynak-v0.3.zip"
set "repo=https://github.com/JrSpatt/Spattube.git"
set "stage=%TEMP%\Spattube-deploy-%RANDOM%-%RANDOM%"
if not exist "%archive%" goto :missing
if exist "%stage%" goto :failed
git clone "%repo%" "%stage%" || goto :failed
pushd "%stage%" || goto :failed
git show-ref --verify --quiet refs/remotes/origin/main
if errorlevel 1 (
  git switch -C main || goto :failed
) else (
  git switch main || goto :failed
)
tar.exe -xf "%archive%" || goto :failed
git add -A || goto :failed
git diff --cached --quiet
if errorlevel 2 goto :failed
if not errorlevel 1 goto :unchanged
git commit -m "Spattube: Windows, extension and release update" || goto :failed
git push -u origin main || goto :failed
echo Push tamamlandi.
goto :done
:unchanged
echo Gonderilecek degisiklik yok.
:done
popd
pause
exit /b 0
:missing
echo Kaynak ZIP bulunamadi: "%archive%"
:failed
echo Deploy tamamlanamadi.
pause
exit /b 1
