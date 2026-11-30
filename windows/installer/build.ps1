param(
    [Parameter(Mandatory)][ValidatePattern('^\d+\.\d+(?:\.\d+){0,2}$')][string]$Version,
    [string]$SignToolPath = 'signtool.exe',
    [ValidatePattern('^$|^[0-9a-fA-F]{40}$')][string]$CertificateThumbprint
)
$ErrorActionPreference = 'Stop'
$compiler = Get-Command ISCC.exe -ErrorAction SilentlyContinue
if (-not $compiler) {
    $compilerPath = @(
        (Join-Path ${env:ProgramFiles(x86)} 'Inno Setup 6\ISCC.exe'),
        (Join-Path $env:ProgramFiles 'Inno Setup 7\ISCC.exe')
    ) | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } | Select-Object -First 1
    if (-not $compilerPath) { throw 'Inno Setup derleyicisi bulunamadı.' }
} else { $compilerPath = $compiler.Source }
$options = @("/DAppVersion=$Version")
if ($CertificateThumbprint) {
    $signer = (Get-Command $SignToolPath -ErrorAction Stop).Source
    $sign = '$q' + $signer + '$q sign /sha1 ' + $CertificateThumbprint + ' /fd SHA256 /tr https://timestamp.digicert.com /td SHA256 $f'
    $options += '/DSignInstaller', ('/Sspattube=' + $sign)
}
& $compilerPath @options (Join-Path $PSScriptRoot 'Spattube.iss')
if ($LASTEXITCODE -ne 0) { throw "Windows kurulum paketi oluşturulamadı ($LASTEXITCODE)." }
