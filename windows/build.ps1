$ErrorActionPreference = 'Stop'
$out = Join-Path $PSScriptRoot 'dist'
foreach ($project in @('Spattube.App','Spattube.NativeHost')) {
    $source = Join-Path $PSScriptRoot "src/$project/$project.csproj"
    dotnet publish $source -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:IncludeNativeLibrariesForSelfExtract=true -p:EnableCompressionInSingleFile=true -p:DebugType=None -p:DebugSymbols=false -o $out
    if ($LASTEXITCODE -ne 0) { throw "Derleme başarısız ($project, $LASTEXITCODE)." }
}
foreach ($required in @('Spattube.exe','Spattube.NativeHost.exe','extension/manifest.json')) {
    if (-not (Test-Path -LiteralPath (Join-Path $out $required) -PathType Leaf)) { throw "Paket dosyası eksik ($required)." }
}
Write-Host "Windows paketi hazır. $out"
