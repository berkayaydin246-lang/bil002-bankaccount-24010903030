$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$credential = 'target/asama-8/private/access.dpapi'

git -C $repo check-ignore -q -- $credential
if ($LASTEXITCODE -ne 0) {
    throw 'Credential path must be ignored by Git.'
}
if (git -C $repo ls-files -- $credential) {
    throw 'Credential path is tracked by Git.'
}

$secret = Read-Host 'Enter the lab token or its HTTPS base URL (hidden input)' -AsSecureString
if ($secret.Length -eq 0) {
    throw 'No credential supplied.'
}

$path = Join-Path $repo $credential
$null = New-Item -ItemType Directory -Force -Path (Split-Path -Parent $path)
$secret | ConvertFrom-SecureString | Set-Content -LiteralPath $path -Encoding ASCII
Write-Output 'Credential saved for this Windows account.'
