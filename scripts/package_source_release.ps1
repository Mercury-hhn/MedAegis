param(
    [string]$OutputName = '',
    [switch]$IncludeLocalSecrets
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$repoRoot = Split-Path -Parent $PSScriptRoot
$releaseRoot = Join-Path $repoRoot 'release'
$localRedisRuntimeCandidates = @(
    'D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service',
    'C:\Program Files\Redis'
)
$localRedisRuntimeSource = $null

foreach ($candidate in $localRedisRuntimeCandidates) {
    if ((Test-Path (Join-Path $candidate 'redis-server.exe')) -and (Test-Path (Join-Path $candidate 'redis-cli.exe'))) {
        $localRedisRuntimeSource = $candidate
        break
    }
}

if ([string]::IsNullOrWhiteSpace($OutputName)) {
    if ($IncludeLocalSecrets) {
        $OutputName = 'health_boot_source_with_local_key'
    } else {
        $OutputName = 'health_boot_source'
    }
}

$bundleDir = Join-Path $releaseRoot $OutputName
$zipPath = $bundleDir + '.zip'
$excludeDirectories = @('.git', '.idea', '.vscode', 'target', 'bin', 'node_modules', 'playwright-report', 'test-results', 'release')

$directoryItems = @(
    @{ Source = Join-Path $repoRoot 'health_backend'; Target = 'health_backend'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'health_common'; Target = 'health_common'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'health_interface'; Target = 'health_interface'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'health_mobile'; Target = 'health_mobile'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'health_service_provider'; Target = 'health_service_provider'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'db'; Target = 'db'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'docs'; Target = 'docs'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'scripts'; Target = 'scripts'; Optional = $false },
    @{ Source = $localRedisRuntimeSource; Target = 'runtime\redis'; Optional = $true },
    @{ Source = Join-Path $repoRoot 'e2e'; Target = 'e2e'; Optional = $true }
)

$fileItems = @(
    @{ Source = Join-Path $repoRoot 'pom.xml'; Target = 'pom.xml'; Optional = $false },
    @{ Source = Join-Path $repoRoot '.gitignore'; Target = '.gitignore'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'README.md'; Target = 'README.md'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT.md'; Target = 'DEPLOYMENT.md'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT_FRESH_INSTALL.md'; Target = 'DEPLOYMENT_FRESH_INSTALL.md'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT_QUICK_CHECK.md'; Target = 'DEPLOYMENT_QUICK_CHECK.md'; Optional = $false },
    @{ Source = Join-Path $repoRoot 'package.json'; Target = 'package.json'; Optional = $true },
    @{ Source = Join-Path $repoRoot 'package-lock.json'; Target = 'package-lock.json'; Optional = $true },
    @{ Source = Join-Path $repoRoot 'playwright.config.js'; Target = 'playwright.config.js'; Optional = $true },
    @{ Source = Join-Path $repoRoot '.env.health.local.example'; Target = '.env.health.local.example'; Optional = $true }
)

if ($IncludeLocalSecrets) {
    $fileItems += @{ Source = Join-Path $repoRoot '.env.health.local'; Target = '.env.health.local'; Optional = $false }
}

function Copy-DirectoryFiltered([string]$source, [string]$destination, [string[]]$excludes) {
    if (-not (Test-Path $source)) {
        throw "Missing required source directory: $source"
    }
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    $arguments = @($source, $destination, '/E', '/R:1', '/W:1', '/NFL', '/NDL', '/NJH', '/NJS', '/NP')
    if ($excludes.Count -gt 0) {
        $arguments += '/XD'
        $arguments += $excludes
    }
    & robocopy @arguments | Out-Null
    $code = $LASTEXITCODE
    if ($code -gt 7) {
        throw "robocopy failed for $source with exit code $code"
    }
}

if (Test-Path $bundleDir) {
    Remove-Item -Path $bundleDir -Recurse -Force
}
if (Test-Path $zipPath) {
    Remove-Item -Path $zipPath -Force
}

New-Item -ItemType Directory -Path $bundleDir -Force | Out-Null

foreach ($item in $directoryItems) {
    if (-not (Test-Path $item.Source)) {
        if ($item.Optional) {
            continue
        }
        throw "Missing required source directory: $($item.Source)"
    }
    Copy-DirectoryFiltered -source $item.Source -destination (Join-Path $bundleDir $item.Target) -excludes $excludeDirectories
}

foreach ($item in $fileItems) {
    if (-not (Test-Path $item.Source)) {
        if ($item.Optional) {
            continue
        }
        throw "Missing required source file: $($item.Source)"
    }
    $targetPath = Join-Path $bundleDir $item.Target
    $targetDir = Split-Path -Parent $targetPath
    if ($targetDir) {
        New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
    }
    Copy-Item -Path $item.Source -Destination $targetPath -Force
}

Compress-Archive -Path (Join-Path $bundleDir '*') -DestinationPath $zipPath -Force

Write-Host "[health_boot] source bundle ready: $bundleDir"
Write-Host "[health_boot] source zip ready: $zipPath"
