# Shared by make-keys.ps1 and sign.ps1. Nothing here sends anything anywhere: it only downloads from Google and GitHub.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'  # in PowerShell 5 the progress bar makes a big download take ten minutes
$Folder = Join-Path $HOME 'NextAppsKeys'
$Tools = Join-Path $Folder 'tools'

function Find-Java {
    $found = Get-Command keytool -ErrorAction SilentlyContinue
    if ($found) { return (Split-Path $found.Source) }
    foreach ($base in 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Microsoft', 'C:\Program Files\Java') {
        $k = Get-ChildItem $base -Recurse -Filter keytool.exe -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($k) { return $k.DirectoryName }
    }
    throw 'Java is missing. Run this once, close the window, open it again: winget install EclipseAdoptium.Temurin.21.JDK'
}

# Google's own signing program. The list and the file both come from dl.google.com, and the file is checked against the list.
function Get-BuildTools {
    $ready = Get-ChildItem $Tools -Recurse -Filter apksigner.jar -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($ready) { return $ready.Directory.Parent.FullName }
    New-Item -ItemType Directory -Force $Tools | Out-Null
    $base = 'https://dl.google.com/android/repository/'
    [xml]$list = (Invoke-WebRequest ($base + 'repository2-3.xml') -UseBasicParsing).Content
    $package = $list.'sdk-repository'.remotePackage | Where-Object { $_.path -eq 'build-tools;36.0.0' }
    $archive = ($package.archives.archive | Where-Object { $_.'host-os' -eq 'windows' }).complete
    $sum = if ($archive.checksum.'#text') { $archive.checksum.'#text' } else { $archive.checksum }
    $zip = Join-Path $Tools 'build-tools.zip'
    Invoke-WebRequest ($base + $archive.url) -OutFile $zip -UseBasicParsing
    if ((Get-FileHash $zip -Algorithm SHA1).Hash -ne $sum) { throw 'The download from Google is damaged. Try again.' }
    Expand-Archive $zip $Tools
    return (Get-ChildItem $Tools -Recurse -Filter apksigner.jar | Select-Object -First 1).Directory.Parent.FullName
}

function Get-Fingerprint($bin, $store, $alias, $password) {
    $env:NEXT_PASS = $password
    $text = & "$bin\keytool" -list -v -keystore $store -alias $alias -storepass:env NEXT_PASS | Out-String
    $env:NEXT_PASS = $null
    if ($text -notmatch 'SHA256:\s*([0-9A-F:]{95})') { throw "Could not read $store" }
    return $Matches[1].Replace(':', '')
}

function Read-Password($what) {
    $s = Read-Host $what -AsSecureString
    return [System.Net.NetworkCredential]::new('', $s).Password
}
