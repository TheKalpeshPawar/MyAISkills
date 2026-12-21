# Builds MyAISkills from source and installs it for the current user on Windows.
$ErrorActionPreference = 'Stop'

function Get-JavaBin {
    if ($env:JAVA_HOME) { return Join-Path $env:JAVA_HOME 'bin' }
    $java = Get-Command java -ErrorAction SilentlyContinue
    if (-not $java) { throw 'Java was not found. Install a JDK, version 17 or newer.' }
    return Split-Path $java.Source
}

$javaBin = Get-JavaBin
$versionText = & cmd /c "`"$javaBin\java.exe`" -version 2>&1" | Out-String
if ($versionText -notmatch '"(\d+)' -or [int]$Matches[1] -lt 17) {
    throw 'This Java is too old. Install a JDK, version 17 or newer.'
}
if (-not (Test-Path (Join-Path $javaBin 'jpackage.exe'))) {
    throw 'This Java has no jpackage tool. Set JAVA_HOME to a full JDK.'
}

$clone = $null
if ($PSScriptRoot -and (Test-Path (Join-Path $PSScriptRoot 'gradlew.bat'))) {
    $source = $PSScriptRoot
} else {
    $repository = if ($env:MYAISKILLS_REPO) { $env:MYAISKILLS_REPO } else { 'https://github.com/TheKalpeshPawar/MyAISkills.git' }
    $clone = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid())
    git clone --depth 1 $repository $clone
    if ($LASTEXITCODE -ne 0) { throw 'The repository could not be cloned.' }
    $source = $clone
}

try {
    Push-Location $source
    try {
        & .\gradlew.bat --console=plain :app:createDistributable
        if ($LASTEXITCODE -ne 0) { throw 'The build failed.' }
    } finally {
        Pop-Location
    }

    $target = Join-Path $env:LOCALAPPDATA 'Programs\MyAISkills'
    if (Test-Path $target) { Remove-Item $target -Recurse -Force }
    New-Item (Split-Path $target) -ItemType Directory -Force | Out-Null
    Copy-Item (Join-Path $source 'app\build\compose\binaries\main\app\MyAISkills') $target -Recurse

    $shortcutPath = Join-Path ([Environment]::GetFolderPath('Programs')) 'MyAISkills.lnk'
    $shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcutPath)
    $shortcut.TargetPath = Join-Path $target 'MyAISkills.exe'
    $shortcut.Save()
    Write-Host 'Installed. Open MyAISkills from the Start menu.'
} finally {
    if ($clone -and (Test-Path $clone)) { Remove-Item $clone -Recurse -Force }
}
