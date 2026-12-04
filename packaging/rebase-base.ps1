# Moves the package baseline to the current remote main, but only when every commit made on the
# remote since the old baseline is a Spattube deploy ("Spattube vX.Y"). Anything else must be reviewed first.
param([Parameter(Mandatory)][string]$Repository)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$manifestPath = Join-Path $root 'source-manifest.json'
if (-not (Test-Path -LiteralPath $manifestPath -PathType Leaf)) { throw 'Extract the delivered source ZIP first.' }
$text = [IO.File]::ReadAllText($manifestPath)
$manifest = $text | ConvertFrom-Json
if ($manifest.base -notmatch '\A[0-9a-f]{40}\z') { throw 'Invalid source baseline.' }
$git = (Get-Command git.exe -ErrorAction Stop).Source
$temporary = [IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd([IO.Path]::DirectorySeparatorChar)
$mirror = Join-Path $temporary ('spattube-rebase-' + [guid]::NewGuid().ToString('N'))
try {
    & $git -c core.longpaths=true clone --no-tags --bare --branch main -- $Repository $mirror
    if ($LASTEXITCODE -ne 0) { throw 'Could not read the remote repository.' }
    $tip = (& $git --git-dir=$mirror rev-parse HEAD).Trim()
    if ($LASTEXITCODE -ne 0) { throw 'Could not read the remote tip.' }
    if ($tip -eq $manifest.base) { Write-Host 'The baseline is already the current remote main.'; return }
    & $git --git-dir=$mirror merge-base --is-ancestor $manifest.base $tip
    if ($LASTEXITCODE -ne 0) { throw 'Remote main does not contain this package baseline.' }
    $subjects = @(& $git --git-dir=$mirror log --format=%s "$($manifest.base)..$tip")
    $foreign = @($subjects | Where-Object { $_ -notmatch '\ASpattube v\d' })
    if ($foreign.Count -gt 0) { throw "Remote main has commits that are not Spattube deploys: $($foreign -join '; '). Review them first." }
    $updated = [regex]::Replace($text, '"base"\s*:\s*"[0-9a-f]{40}"', '"base": "' + $tip + '"')
    [IO.File]::WriteAllText($manifestPath, $updated, [Text.UTF8Encoding]::new($false))
    Write-Host "Baseline moved to $tip ($($subjects.Count) earlier Spattube releases)."
} finally {
    if (Test-Path -LiteralPath $mirror) { Remove-Item -LiteralPath $mirror -Recurse -Force -ErrorAction SilentlyContinue }
}
