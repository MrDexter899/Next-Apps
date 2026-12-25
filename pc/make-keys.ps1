# Makes the three keys of the Next family on this computer. Run it once. Read docs/KEYS.md first.
param([string]$TestPassword)  # only for the automatic test of this script
. "$PSScriptRoot\common.ps1"
$bin = Find-Java
New-Item -ItemType Directory -Force $Folder | Out-Null
$keys = @(
    @{ Alias = 'family'; Why = 'signs all apps except Vault and Auth' },
    @{ Alias = 'index';  Why = 'signs the list that the store reads' },
    @{ Alias = 'vault';  Why = 'signs Next Vault and Next Auth, and never leaves this computer and the two USB sticks' })
foreach ($k in $keys) {
    $file = Join-Path $Folder "$($k.Alias).p12"
    if (Test-Path $file) { Write-Host "$($k.Alias): already there, left as it is"; continue }
    Write-Host "`n$($k.Alias).p12  $($k.Why)" -ForegroundColor Cyan
    if ($TestPassword) { $one = $two = $TestPassword }
    else { do {
        $one = Read-Password 'New password (12 letters or more, write it on paper)'
        $two = Read-Password 'The same password again'
        if ($one -ne $two) { Write-Host 'They are not the same.' }
        elseif ($one.Length -lt 12) { Write-Host 'Too short.' }
    } until ($one -eq $two -and $one.Length -ge 12) }
    $env:NEXT_PASS = $one
    & "$bin\keytool" -genkeypair -keystore $file -storetype PKCS12 -alias $k.Alias -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 18250 -dname "CN=Next Apps $($k.Alias)" -storepass:env NEXT_PASS -keypass:env NEXT_PASS
    $env:NEXT_PASS = $null
    if ($LASTEXITCODE -ne 0) { throw 'The key was not made.' }
    Get-Fingerprint $bin $file $k.Alias $one | Set-Content (Join-Path $Folder "$($k.Alias)-fingerprint.txt")
    if ($k.Alias -ne 'vault') {
        # GitHub only takes text. This file IS the key: delete it after pasting.
        [Convert]::ToBase64String([IO.File]::ReadAllBytes($file)) | Set-Content (Join-Path $Folder "PASTE-IN-GITHUB-THEN-DELETE-$($k.Alias).txt")
    }
}
Write-Host "`nDone. Everything is in $Folder. Now copy the folder to two USB sticks." -ForegroundColor Green
Write-Host 'The three fingerprints are not secret:'
foreach ($k in $keys) { Write-Host "$($k.Alias): $(Get-Content (Join-Path $Folder "$($k.Alias)-fingerprint.txt"))" }
