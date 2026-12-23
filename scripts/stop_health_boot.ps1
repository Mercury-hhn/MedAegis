param()

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$ports = @(81, 82, 84)
$runtimeDir = Join-Path $env:TEMP 'health_boot_runtime'
$redisRuntimeFile = Join-Path $runtimeDir 'redis-runtime.json'

function Write-Step([string]$message) {
    Write-Host "[health_boot] $message"
}

function Stop-ManagedRedis() {
    if (-not (Test-Path $redisRuntimeFile)) {
        return
    }
    try {
        $redisInfo = Get-Content $redisRuntimeFile -Raw | ConvertFrom-Json
        if (-not $redisInfo.Managed) {
            return
        }
        if ($redisInfo.Mode -eq 'windows' -and $redisInfo.ProcessId) {
            Stop-Process -Id ([int]$redisInfo.ProcessId) -Force -ErrorAction SilentlyContinue
            Write-Step ("Stopped managed Redis on port " + $redisInfo.Port)
        }
    } finally {
        Remove-Item $redisRuntimeFile -Force -ErrorAction SilentlyContinue
    }
}

$listeners = @(Get-NetTCPConnection -State Listen -LocalPort $ports -ErrorAction SilentlyContinue |
    Select-Object LocalPort, OwningProcess -Unique |
    Sort-Object LocalPort)

if ($listeners.Count) {
    foreach ($listener in $listeners) {
        Write-Step ("Stopping port " + $listener.LocalPort + " process " + $listener.OwningProcess)
        Stop-Process -Id $listener.OwningProcess -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 2
} else {
    Write-Step 'No listeners found on 81/82/84'
}

Stop-ManagedRedis
Write-Step 'health_boot services stopped'
