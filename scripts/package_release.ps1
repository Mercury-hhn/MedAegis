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
        $OutputName = 'health_boot_release_with_local_key'
    } else {
        $OutputName = 'health_boot_release'
    }
}

$bundleDir = Join-Path $releaseRoot $OutputName
$zipPath = $bundleDir + '.zip'

$items = @(
    @{ Source = Join-Path $repoRoot 'health_service_provider\target\health_service_provider-1.0-SNAPSHOT.jar'; Target = 'health_service_provider\target\health_service_provider-1.0-SNAPSHOT.jar' },
    @{ Source = Join-Path $repoRoot 'health_backend\target\health_backend-1.0-SNAPSHOT.jar'; Target = 'health_backend\target\health_backend-1.0-SNAPSHOT.jar' },
    @{ Source = Join-Path $repoRoot 'health_mobile\target\health_mobile-1.0-SNAPSHOT.jar'; Target = 'health_mobile\target\health_mobile-1.0-SNAPSHOT.jar' },
    @{ Source = Join-Path $repoRoot 'scripts\start_health_boot.ps1'; Target = 'scripts\start_health_boot.ps1' },
    @{ Source = Join-Path $repoRoot 'scripts\start_health_boot.bat'; Target = 'scripts\start_health_boot.bat' },
    @{ Source = Join-Path $repoRoot 'scripts\stop_health_boot.ps1'; Target = 'scripts\stop_health_boot.ps1' },
    @{ Source = Join-Path $repoRoot 'scripts\stop_health_boot.bat'; Target = 'scripts\stop_health_boot.bat' },
    @{ Source = Join-Path $repoRoot 'scripts\export_health_test_baseline.ps1'; Target = 'scripts\export_health_test_baseline.ps1' },
    @{ Source = Join-Path $repoRoot 'scripts\restore_health_test_demo.ps1'; Target = 'scripts\restore_health_test_demo.ps1' },
    @{ Source = Join-Path $repoRoot 'scripts\smoke_realistic_demo.ps1'; Target = 'scripts\smoke_realistic_demo.ps1' },
    @{ Source = Join-Path $repoRoot 'db\health_test.sql'; Target = 'db\health_test.sql' },
    @{ Source = Join-Path $repoRoot 'db\health_test_cleanup_enriched_20260315.sql'; Target = 'db\health_test_cleanup_enriched_20260315.sql' },
    @{ Source = Join-Path $repoRoot 'db\migrations'; Target = 'db\migrations'; IsDirectory = $true },
    @{ Source = Join-Path $repoRoot 'db\baselines'; Target = 'db\baselines'; IsDirectory = $true },
    @{ Source = Join-Path $repoRoot 'db\README.md'; Target = 'db\README.md' },
    @{ Source = Join-Path $repoRoot 'db\DEMO_BASELINE.md'; Target = 'db\DEMO_BASELINE.md' },
    @{ Source = Join-Path $repoRoot 'docs\testing'; Target = 'docs\testing'; IsDirectory = $true },
    @{ Source = Join-Path $repoRoot 'README.md'; Target = 'README.md' },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT.md'; Target = 'DEPLOYMENT.md' },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT_FRESH_INSTALL.md'; Target = 'DEPLOYMENT_FRESH_INSTALL.md' },
    @{ Source = Join-Path $repoRoot 'DEPLOYMENT_QUICK_CHECK.md'; Target = 'DEPLOYMENT_QUICK_CHECK.md' }
)

if ($localRedisRuntimeSource) {
    $items += @{ Source = $localRedisRuntimeSource; Target = 'runtime\redis'; IsDirectory = $true }
}

if ($IncludeLocalSecrets) {
    $localEnvFile = Join-Path $repoRoot '.env.health.local'
    if (-not (Test-Path $localEnvFile)) {
        throw "Missing local secret file: $localEnvFile"
    }
    $items += @{ Source = $localEnvFile; Target = '.env.health.local' }
}

if (Test-Path $bundleDir) {
    Remove-Item -Path $bundleDir -Recurse -Force
}
if (Test-Path $zipPath) {
    Remove-Item -Path $zipPath -Force
}

New-Item -ItemType Directory -Path $bundleDir -Force | Out-Null

foreach ($item in $items) {
    if (-not (Test-Path $item.Source)) {
        throw "Missing required artifact: $($item.Source)"
    }
    $targetPath = Join-Path $bundleDir $item.Target
    if (($item.ContainsKey('IsDirectory')) -and $item.IsDirectory) {
        $targetDir = Split-Path -Parent $targetPath
        if ($targetDir) {
            New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
        }
        Copy-Item -Path $item.Source -Destination $targetPath -Recurse -Force
    } else {
        $targetDir = Split-Path -Parent $targetPath
        New-Item -ItemType Directory -Path $targetDir -Force | Out-Null
        Copy-Item -Path $item.Source -Destination $targetPath -Force
    }
}

Compress-Archive -Path (Join-Path $bundleDir '*') -DestinationPath $zipPath -Force

Write-Host "[health_boot] release bundle ready: $bundleDir"
Write-Host "[health_boot] release zip ready: $zipPath"
