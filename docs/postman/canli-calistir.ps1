param([switch]$EkVakalar)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$credential = Join-Path $repo 'target/asama-8/private/access.dpapi'
if (-not (Test-Path -LiteralPath $credential -PathType Leaf)) {
    throw 'Local credential missing. Run canli-erisim.ps1 first.'
}

try {
    $secret = (Get-Content -Raw -LiteralPath $credential).Trim() | ConvertTo-SecureString
} catch {
    throw 'The credential could not be read for this Windows account.'
}
$process = [System.Diagnostics.ProcessStartInfo]::new()
$process.FileName = (Get-Command node -CommandType Application).Source
$process.Arguments = '"' + (Join-Path $PSScriptRoot 'canli-kabul.cjs') + '"'
if ($EkVakalar) {
    $process.Arguments += ' --acceptance-only'
}
$process.UseShellExecute = $false
foreach ($name in @('DEBUG', 'NODE_DEBUG', 'NODE_DEBUG_NATIVE', 'NODE_OPTIONS', 'NODE_TLS_REJECT_UNAUTHORIZED')) {
    $process.EnvironmentVariables.Remove($name)
}
$process.EnvironmentVariables['NODE_NO_WARNINGS'] = '1'
$process.EnvironmentVariables['BIL002_LAB_ACCESS'] = [System.Net.NetworkCredential]::new('', $secret).Password
try {
    $child = [System.Diagnostics.Process]::Start($process)
    $process.EnvironmentVariables.Remove('BIL002_LAB_ACCESS')
    $child.WaitForExit()
    $code = $child.ExitCode
    $child.Dispose()
} finally {
    $process.EnvironmentVariables.Remove('BIL002_LAB_ACCESS')
    $secret.Dispose()
}
exit $code
