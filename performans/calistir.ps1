param(
    [Parameter(Mandatory)][ValidateSet('deposit', 'transfer')][string]$Senaryo,
    [Parameter(Mandatory)][string]$JMeterHome,
    [switch]$Yerel
)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
if (-not $env:JAVA_HOME) {
    $env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'User')
}
$secret = $null
try {
    $arguments = @((Join-Path $PSScriptRoot 'kosum.py'), $Senaryo, '--jmeter-home', $JMeterHome)
    if ($Yerel) {
        $arguments += '--local'
    } else {
        $credential = Join-Path $project 'target/asama-8/private/access.dpapi'
        if (-not (Test-Path -LiteralPath $credential -PathType Leaf)) {
            throw 'Run docs/postman/canli-erisim.ps1 to save the lab credential.'
        }
        try {
            $secret = (Get-Content -Raw -LiteralPath $credential).Trim() | ConvertTo-SecureString
        } catch {
            throw 'The lab credential could not be read for this Windows account.'
        }
        $env:BIL002_LAB_ACCESS = [System.Net.NetworkCredential]::new('', $secret).Password
    }
    python @arguments
    $code = $LASTEXITCODE
} finally {
    Remove-Item Env:BIL002_LAB_ACCESS -ErrorAction SilentlyContinue
    if ($secret) { $secret.Dispose() }
}
exit $code
