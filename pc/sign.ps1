# Signs one version of Next Vault or Next Auth on this computer.   .\sign.ps1 vault 4630
param([Parameter(Mandatory)][ValidateSet('vault', 'auth')][string]$App, [Parameter(Mandatory)][int]$Version,
      [string]$TestPassword, [string]$TestFile)  # the last two are only for the automatic test
. "$PSScriptRoot\common.ps1"
$bin = Find-Java
$kit = Get-BuildTools
$key = Join-Path $Folder 'vault.p12'
if (-not (Test-Path $key)) { throw "vault.p12 is not in $Folder. Copy it from the USB stick." }
$release = "https://github.com/MrDexter899/Next-Apps/releases"
$in = Join-Path $Folder "$App-$Version-unsigned.apk"
$out = Join-Path $Folder "$App.apk"
if ($TestFile) { Copy-Item $TestFile $in -Force }
else { Invoke-WebRequest "$release/download/$App-$Version/$App-unsigned.apk" -OutFile $in -UseBasicParsing }

# Checked here again, on your own computer: even a stolen GitHub account cannot talk its way past this.
$badging = (& "$kit\aapt2.exe" dump badging $in) -join "`n"
if ($badging -notmatch "package: name='nextapps\.$App(\.test)?' versionCode='$Version'") { throw 'This is not the app or the version you asked for. NOT signed.' }
$permissions = [regex]::Matches($badging, "uses-permission[^:]*: name='([^']+)'") | ForEach-Object { $_.Groups[1].Value }
$bad = $permissions | Where-Object { $_ -match '\.(INTERNET|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|CHANGE_WIFI_STATE|ACCESS_LOCAL_NETWORK|NEARBY_WIFI_DEVICES|BLUETOOTH\w*|READ_SMS|RECEIVE_SMS|SEND_SMS|READ_CONTACTS|MANAGE_EXTERNAL_STORAGE|REQUEST_INSTALL_PACKAGES|QUERY_ALL_PACKAGES|SYSTEM_ALERT_WINDOW)$' }
if ($bad) { throw "DANGER: it asks for $($bad -join ', '). NOT signed. Do not install it, and look at your GitHub account." }
if ($badging -match 'application-debuggable') { throw 'It is a debug build. NOT signed.' }
Write-Host "No internet permission. It asks for:" -ForegroundColor Green
$permissions | ForEach-Object { Write-Host "  $_" }

$env:NEXT_PASS = if ($TestPassword) { $TestPassword } else { Read-Password 'Password of vault.p12' }
& "$bin\java" -jar "$kit\lib\apksigner.jar" sign --ks $key --ks-type PKCS12 --ks-key-alias vault --ks-pass env:NEXT_PASS --v1-signing-enabled false --v4-signing-enabled false --out $out $in
$ok = $LASTEXITCODE -eq 0
$env:NEXT_PASS = $null
if (-not $ok) { throw 'Not signed. Wrong password?' }
$certificate = (& "$bin\java" -jar "$kit\lib\apksigner.jar" verify --print-certs $out) -join "`n"
$want = (Get-Content (Join-Path $Folder 'vault-fingerprint.txt')).Trim()
if ($certificate -notmatch "SHA-256 digest: $want") { throw 'Signed with an unexpected key.' }
Write-Host "Signed: $out" -ForegroundColor Green
if (-not $TestFile) { Start-Process "$release/tag/$App-$Version"; Start-Process explorer.exe "/select,$out" }
