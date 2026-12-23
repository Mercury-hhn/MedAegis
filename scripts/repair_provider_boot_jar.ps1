param()

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$repoRoot = Split-Path -Parent $PSScriptRoot
$workDir = Join-Path $repoRoot '.tmp_provider_boot'
$providerTargetDir = Join-Path $repoRoot 'health_service_provider\target'
$sourceJar = Join-Path $providerTargetDir 'health_service_provider-1.0-SNAPSHOT.jar.original'
if (-not (Test-Path $sourceJar)) {
    $sourceJar = Join-Path $providerTargetDir 'health_service_provider-1.0-SNAPSHOT.jar'
}
$backendJar = Join-Path $repoRoot 'health_backend\target\health_backend-1.0-SNAPSHOT.jar'
$runtimeDepsDir = Join-Path $repoRoot 'health_service_provider\health_service_provider\target\runtime-deps'
$outputJar = Join-Path $providerTargetDir 'health_service_provider-1.0-SNAPSHOT.jar'
$jarExe = Join-Path $env:JAVA_HOME 'bin\jar.exe'

if (-not (Test-Path $jarExe)) {
    $jarCommand = Get-Command jar -ErrorAction SilentlyContinue
    if ($jarCommand) {
        $jarExe = $jarCommand.Source
    } else {
        throw 'jar.exe not found. Configure JAVA_HOME or PATH.'
    }
}

if (-not (Test-Path $sourceJar)) {
    throw "Provider source jar not found: $sourceJar"
}
if (-not (Test-Path $backendJar)) {
    throw "Backend boot jar not found: $backendJar"
}
if (-not (Test-Path $runtimeDepsDir)) {
    throw "Provider runtime dependency dir not found: $runtimeDepsDir"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem

Remove-Item -Recurse -Force $workDir -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path $workDir | Out-Null
New-Item -ItemType Directory -Path (Join-Path $workDir 'BOOT-INF\classes') | Out-Null
New-Item -ItemType Directory -Path (Join-Path $workDir 'BOOT-INF\lib') | Out-Null
New-Item -ItemType Directory -Path (Join-Path $workDir 'META-INF') | Out-Null

[IO.Compression.ZipFile]::ExtractToDirectory($sourceJar, (Join-Path $workDir 'BOOT-INF\classes'))

$backendZip = [IO.Compression.ZipFile]::OpenRead($backendJar)
try {
    foreach ($entry in $backendZip.Entries) {
        if ($entry.FullName -notlike 'org/springframework/boot/loader/*') {
            continue
        }
        $targetPath = Join-Path $workDir $entry.FullName
        $targetDir = Split-Path -Parent $targetPath
        if ($targetDir) {
            New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
        }
        if ([string]::IsNullOrEmpty($entry.Name)) {
            continue
        }
        $stream = $entry.Open()
        $output = [IO.File]::Create($targetPath)
        try {
            $stream.CopyTo($output)
        } finally {
            $output.Dispose()
            $stream.Dispose()
        }
    }
} finally {
    $backendZip.Dispose()
}

Copy-Item -Path (Join-Path $runtimeDepsDir '*.jar') -Destination (Join-Path $workDir 'BOOT-INF\lib') -Force

$manifestContent = @(
    'Manifest-Version: 1.0'
    'Main-Class: org.springframework.boot.loader.JarLauncher'
    'Start-Class: com.healthboot.ProviderApplication'
    'Spring-Boot-Version: 2.1.8.RELEASE'
    'Spring-Boot-Classes: BOOT-INF/classes/'
    'Spring-Boot-Lib: BOOT-INF/lib/'
    ''
    ''
) -join [Environment]::NewLine
[IO.File]::WriteAllText((Join-Path $workDir 'META-INF\MANIFEST.MF'), $manifestContent, [Text.Encoding]::ASCII)

Remove-Item $outputJar -Force -ErrorAction SilentlyContinue

Push-Location $workDir
try {
    & $jarExe c0fm $outputJar .\META-INF\MANIFEST.MF .
} finally {
    Pop-Location
}

& $jarExe tf $outputJar | Select-String 'META-INF/MANIFEST.MF|BOOT-INF/classes/com/healthboot/ProviderApplication.class|org/springframework/boot/loader/JarLauncher.class' | ForEach-Object {
    Write-Host $_.Line
}

Write-Host "[health_boot] provider boot jar repaired: $outputJar"
