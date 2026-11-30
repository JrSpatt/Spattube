param(
    [Parameter(Mandatory)][ValidatePattern('^\d+\.\d+(?:\.\d+){0,2}$')][string]$Version,
    [ValidateSet('Chromium','Firefox')][string]$Browser = 'Chromium',
    [ValidateSet('Zip','Crx','Xpi')][string]$Format = 'Zip',
    [string]$ChromiumPath,
    [string]$PrivateKeyPath
)
$ErrorActionPreference = 'Stop'
if ($Format -eq 'Crx' -and $Browser -ne 'Chromium') { throw 'CRX requires Chromium.' }
if ($Format -eq 'Xpi' -and $Browser -ne 'Firefox') { throw 'XPI requires Firefox.' }
$source = Join-Path (Split-Path $PSScriptRoot) 'extension'
$output = Join-Path $PSScriptRoot 'out'
[IO.Directory]::CreateDirectory($output) | Out-Null
$tempRoot = [IO.Path]::GetTempPath()
$stage = Join-Path $tempRoot ('spattube-extension-' + [guid]::NewGuid().ToString('N'))
$bundle = Join-Path $stage 'Spattube'
[IO.Directory]::CreateDirectory($bundle) | Out-Null
try {
    foreach ($file in @('manifest.json','background.js','content.js','content.css','popup.html','popup.css','popup.js','icons')) {
        Copy-Item -LiteralPath (Join-Path $source $file) -Destination $bundle -Recurse
    }
    $path = Join-Path $bundle 'manifest.json'
    $manifest = Get-Content -LiteralPath $path -Raw | ConvertFrom-Json -AsHashtable
    $manifest.version = $Version
    if ($Browser -eq 'Firefox') {
        $manifest.Remove('key')
        $manifest.background = @{ scripts = @('background.js') }
        $manifest.browser_specific_settings = @{
            gecko = @{
                id = 'spattube@jrspatt.github.io'
                strict_min_version = '140.0'
                data_collection_permissions = @{ required = @('none') }
            }
        }
    }
    $manifest | ConvertTo-Json -Depth 20 | Set-Content -LiteralPath $path -Encoding utf8NoBOM
    $name = "Spattube-Extension-$Browser-v$Version"
    switch ($Format) {
        'Zip' { Compress-Archive -Path (Join-Path $bundle '*') -DestinationPath (Join-Path $output "$name.zip") }
        'Crx' {
            if (-not $PrivateKeyPath -or -not $ChromiumPath -or -not (Test-Path -LiteralPath $PrivateKeyPath -PathType Leaf) -or
                -not (Test-Path -LiteralPath $ChromiumPath -PathType Leaf)) {
                throw 'A Chromium executable and the existing extension PEM key are required.'
            }
            $key = (Resolve-Path -LiteralPath $PrivateKeyPath).Path
            $derive = 'const fs=require("fs"),c=require("crypto");process.stdout.write(c.createPublicKey(fs.readFileSync(process.argv[1])).export({type:"spki",format:"der"}).toString("base64"));'
            $public = & node -e $derive $key
            if ($LASTEXITCODE -or $public -cne $manifest.key) { throw 'PEM does not match the current extension identity.' }
            $browser = (Resolve-Path -LiteralPath $ChromiumPath).Path
            & $browser "--pack-extension=$bundle" "--pack-extension-key=$key" "--user-data-dir=$stage/profile"
            $crx = "$bundle.crx"
            for ($attempt = 0; $attempt -lt 40 -and -not (Test-Path -LiteralPath $crx); $attempt++) {
                Start-Sleep -Milliseconds 250
            }
            if (-not (Test-Path -LiteralPath $crx -PathType Leaf)) { throw 'Chromium did not produce a CRX.' }
            [IO.File]::Copy($crx, (Join-Path $output "$name.crx"))
        }
        'Xpi' {
            if (-not $env:WEB_EXT_API_KEY -or -not $env:WEB_EXT_API_SECRET) { throw 'AMO signing credentials are required.' }
            & web-ext sign --channel unlisted --source-dir $bundle --artifacts-dir $output
            if ($LASTEXITCODE) { throw 'Mozilla XPI signing failed.' }
        }
    }
} finally {
    $target = [IO.Path]::GetFullPath($stage)
    if ([IO.Directory]::Exists($target) -and
        [IO.Path]::GetDirectoryName($target) -eq [IO.Path]::GetFullPath($tempRoot).TrimEnd([IO.Path]::DirectorySeparatorChar) -and
        [IO.Path]::GetFileName($target) -like 'spattube-extension-*') {
        Remove-Item -LiteralPath $target -Recurse -Force
    }
}
