@echo off
setlocal EnableExtensions DisableDelayedExpansion
set "pack=%~dp0Spattube-Kaynak-v1.0.zip"
set "expectedHash=PACKAGE_SHA256"
set "base=6d29c2a12df5348326478002cf8c0daa242ebfd5"
set "stage=%TEMP%\Spattube-v1-%RANDOM%-%RANDOM%"
if not exist "%pack%" goto :fail
if exist "%stage%" goto :fail
if "%expectedHash%"=="PACKAGE_SHA256" (
  echo ZIP ile birlikte teslim edilen deploy.bat dosyasini kullanin.
  goto :fail
)
powershell.exe -NoProfile -Command "if ((Get-FileHash -LiteralPath $env:pack -ErrorAction Stop).Hash -ne $env:expectedHash) { exit 1 }" || goto :fail
git -c core.longpaths=true clone --single-branch --branch main https://github.com/JrSpatt/Spattube.git "%stage%" || goto :fail
pushd "%stage%" || goto :fail
git config core.longpaths true || goto :failedInRepo
for /f %%H in ('git rev-parse HEAD') do set "remoteHead=%%H"
if /i "%remoteHead%"=="%base%" goto :unpack
git log -1 --oneline | findstr.exe /l /e /c:" Spattube v1.0 %expectedHash%" >nul
if not errorlevel 1 goto :unchanged
echo main degismis. Uzak degisiklikleri ezmemek icin duruldu.
goto :failedInRepo
:unpack
tar.exe -xf "%pack%" || goto :failedInRepo
git add --all || goto :failedInRepo
git diff --cached --quiet
if errorlevel 2 goto :failedInRepo
if not errorlevel 1 goto :unchanged
git commit -m "Spattube v1.0 %expectedHash%" || goto :failedInRepo
git push origin HEAD:main || goto :failedInRepo
echo Push tamamlandi. GitHub Actions bu commit icin beta derlemesini otomatik baslatir.
goto :done
:unchanged
echo Bu kaynak surumu zaten depoda. Mevcut derlemeyi asagidaki adresten takip edebilirsiniz.
:done
echo https://github.com/JrSpatt/Spattube/actions/workflows/release.yml
popd
pause
exit /b 0
:failedInRepo
popd
:fail
echo Gonderim tamamlanamadi.
pause
exit /b 1
