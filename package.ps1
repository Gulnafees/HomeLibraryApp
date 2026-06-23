$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

function Write-Section([string]$text) {
    Write-Host ""
    Write-Host " $text"
}

function Ensure-Command([string]$name, [string]$friendlyName) {
    $cmd = Get-Command $name -ErrorAction SilentlyContinue | Select-Object -First 1
    if (-not $cmd) {
        throw "$friendlyName not found. Install a full JDK 17+ and make sure it is on PATH."
    }
    return $cmd.Source
}

function Find-JarTool([string]$javacPath) {
    $candidatePaths = @()

    if ($javacPath) {
        $javaBin = Split-Path -Parent $javacPath
        $candidatePaths += (Join-Path $javaBin 'jar.exe')
        $candidatePaths += (Join-Path (Split-Path -Parent $javaBin) 'bin\jar.exe')
    }

    $roots = @(
        'C:\Program Files\Eclipse Adoptium',
        'C:\Program Files\Java',
        'C:\Program Files\Microsoft',
        'C:\Program Files\Zulu',
        'C:\Program Files\Amazon Corretto'
    )

    foreach ($root in $roots) {
        if (Test-Path $root) {
            $found = Get-ChildItem -Path $root -Filter jar.exe -Recurse -ErrorAction SilentlyContinue |
                Select-Object -First 1
            if ($found) { return $found.FullName }
        }
    }

    foreach ($path in $candidatePaths) {
        if (Test-Path $path) { return $path }
    }

    throw "jar.exe not found. It should come with the JDK."
}

try {
    $root = Split-Path -Parent $MyInvocation.MyCommand.Path
    Set-Location $root

    Write-Host ""
    Write-Host " ================================================================"
    Write-Host "  Nafees Ullah Home Library v2.1.3"
    Write-Host "  Creating Windows Installer (.exe)"
    Write-Host " ================================================================"
    Write-Host ""

    Write-Section "[1/5] Checking Java..."
    $javac = Ensure-Command 'javac' 'javac'
    $javacVersion = & $javac -version 2>&1 | Out-String
    $javacVersion = $javacVersion.Trim()
    Write-Host " Found: $javacVersion"

    Write-Section "[2/5] Checking jpackage..."
    $jpackage = Ensure-Command 'jpackage' 'jpackage'
    $jpackageVersion = & $jpackage --version 2>&1 | Out-String
    $jpackageVersion = $jpackageVersion.Trim()
    Write-Host " Found: jpackage $jpackageVersion"

    Write-Section "[3/5] Compiling source code..."
    $outDir = Join-Path $root 'out'
    if (-not (Test-Path $outDir)) {
        New-Item -ItemType Directory -Path $outDir | Out-Null
    }

    $javaFiles = Get-ChildItem -Path (Join-Path $root 'src') -Recurse -Filter '*.java' |
        Sort-Object FullName |
        ForEach-Object { $_.FullName }

    if (-not $javaFiles) {
        throw "No Java source files were found in src\."
    }

    & $javac -encoding UTF-8 -d $outDir @javaFiles
    if ($LASTEXITCODE -ne 0) {
        throw "Compilation failed. Fix the errors above and try again."
    }
    Write-Host " Compilation successful."

    Write-Section "[4/5] Preparing application bundle..."
    $appInput = Join-Path $root 'app-input'
    if (Test-Path $appInput) {
        Remove-Item $appInput -Recurse -Force
    }
    New-Item -ItemType Directory -Path $appInput | Out-Null

    $manifestPath = Join-Path $root 'manifest.txt'
    [System.IO.File]::WriteAllText($manifestPath, "Main-Class: library.HomeLibraryApp`r`n", (New-Object System.Text.UTF8Encoding($false)))

    $jar = Find-JarTool $javac
    $jarPath = Join-Path $appInput 'HomeLibraryApp.jar'
    & $jar cfm $jarPath $manifestPath -C $outDir .
    $jarResult = $LASTEXITCODE

    Remove-Item $manifestPath -Force -ErrorAction SilentlyContinue

    if ($jarResult -ne 0) {
        throw "Could not create the JAR file."
    }

    foreach ($folder in @('data', 'assets', 'backup')) {
        $source = Join-Path $root $folder
        if (Test-Path $source) {
            Copy-Item -Path $source -Destination $appInput -Recurse -Force
        }
    }

    Write-Host " Bundle ready."

    Write-Section "[5/5] Building installer (this takes 1-3 minutes, please wait)..."
    $installerDir = Join-Path $root 'installer'
    if (Test-Path $installerDir) {
        Remove-Item $installerDir -Recurse -Force
    }
    New-Item -ItemType Directory -Path $installerDir | Out-Null

    $iconPath = Join-Path $root 'assets\icons\app.ico'
    $jpackageArgs = @(
        '--input', $appInput,
        '--name', 'HomeLibrary',
        '--main-jar', 'HomeLibraryApp.jar',
        '--main-class', 'library.HomeLibraryApp',
        '--type', 'exe',
        '--dest', $installerDir,
        '--app-version', '2.1.3',
        '--vendor', 'Nafees Ullah Library',
        '--description', 'Nafees Ullah Home Library Management System',
        '--win-dir-chooser',
        '--win-shortcut',
        '--win-menu',
        '--win-menu-group', 'Home Library',
        '--win-shortcut-prompt',
        '--win-upgrade-uuid', 'f3c1a2b4-d5e6-7f89-ab01-cd2345678901',
        '--java-options', '-Dfile.encoding=UTF-8'
    )

    if (Test-Path $iconPath) {
        $jpackageArgs += @('--icon', $iconPath)
        Write-Host " Using custom icon: assets\icons\app.ico"
    } else {
        Write-Host " No icon found - using default Java icon"
        Write-Host " Tip: place app.ico in assets\icons\ for a custom icon"
    }

    & $jpackage @jpackageArgs
    $pkgResult = $LASTEXITCODE

    if (Test-Path $appInput) {
        Remove-Item $appInput -Recurse -Force
    }

    if ($pkgResult -ne 0) {
        throw @"
Packaging failed.

Most likely cause: WiX Toolset 3.11 is not installed.
Download: https://github.com/wixtoolset/wix3/releases
Install wix311.exe, restart CMD, then try again.
"@
    }

    Write-Host ""
    Write-Host " ================================================================"
    Write-Host "  SUCCESS!"
    Write-Host ""
    Write-Host "  Installer: installer\HomeLibrary-2.1.3.exe"
    Write-Host "  Size: ~80-90 MB (includes Java runtime)"
    Write-Host ""
    Write-Host "  What the installer does for the user:"
    Write-Host "    - Installation wizard with folder chooser"
    Write-Host "    - Desktop shortcut with your custom icon"
    Write-Host "    - Start Menu shortcut under ""Home Library"""
    Write-Host "    - Proper uninstaller in Windows Settings > Apps"
    Write-Host "    - No Java required on their PC"
    Write-Host ""
    Write-Host "  Share this single .exe file via USB, Drive, or GitHub."
    Write-Host " ================================================================"
    Write-Host ""
    exit 0
}
catch {
    Write-Host ""
    Write-Host " ================================================================"
    Write-Host "  ERROR"
    Write-Host " ================================================================"
    Write-Host ""
    Write-Host $_.Exception.Message
    Write-Host ""
    exit 1
}
