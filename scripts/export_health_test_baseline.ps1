param(
    [string]$OutputPath,
    [switch]$NoArchive
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$repoRoot = Split-Path -Parent $PSScriptRoot
$defaultOutputPath = Join-Path $repoRoot 'db\baselines\health_test_demo_baseline_latest.sql'
$localEnvFile = Join-Path $repoRoot '.env.health.local'

function Write-Step([string]$message) {
    Write-Host "[export-baseline] $message"
}

function Import-LocalEnvFile([string]$path) {
    if (-not (Test-Path $path)) {
        return
    }
    foreach ($rawLine in Get-Content -Path $path -Encoding UTF8) {
        if ($null -eq $rawLine) {
            continue
        }
        $line = $rawLine.Trim()
        if ($line.Length -eq 0 -or $line.StartsWith('#')) {
            continue
        }
        $parts = $line.Split('=', 2)
        if ($parts.Count -ne 2) {
            continue
        }
        $key = $parts[0].Trim()
        $value = $parts[1].Trim()
        if ($key.Length -gt 0) {
            [System.Environment]::SetEnvironmentVariable($key, $value, 'Process')
        }
    }
}

function Resolve-CommandPath([string]$commandName) {
    $command = Get-Command $commandName -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }
    return $null
}

function Get-MySqlDumpPath() {
    if ($env:HEALTH_MYSQL_DUMP -and (Test-Path $env:HEALTH_MYSQL_DUMP)) {
        return $env:HEALTH_MYSQL_DUMP
    }
    $mysqldumpPath = Resolve-CommandPath 'mysqldump'
    if ($mysqldumpPath) {
        return $mysqldumpPath
    }
    $candidates = @(
        'D:\JavawebTools\mysql-8.0.42-winx64\bin\mysqldump.exe',
        'D:\JavawebTools\mysql\bin\mysqldump.exe',
        'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe',
        'C:\mysql\bin\mysqldump.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    throw 'mysqldump not found. Install the MySQL client or set HEALTH_MYSQL_DUMP.'
}

function Get-DatabaseConfig() {
    return @{
        Host = if ($env:HEALTH_DB_HOST) { $env:HEALTH_DB_HOST } else { '127.0.0.1' }
        Port = if ($env:HEALTH_DB_PORT) { [int]$env:HEALTH_DB_PORT } else { 3306 }
        User = if ($env:HEALTH_DB_USER) { $env:HEALTH_DB_USER } else { 'root' }
        Password = if ($env:HEALTH_DB_PASSWORD) { $env:HEALTH_DB_PASSWORD } else { 'root' }
        Database = if ($env:HEALTH_DB_NAME) { $env:HEALTH_DB_NAME } else { 'health_test' }
    }
}

Import-LocalEnvFile -path $localEnvFile

$dbConfig = Get-DatabaseConfig
$mysqldumpPath = Get-MySqlDumpPath
$resolvedOutputPath = if ([string]::IsNullOrWhiteSpace($OutputPath)) {
    [System.IO.Path]::GetFullPath($defaultOutputPath)
} else {
    [System.IO.Path]::GetFullPath($OutputPath)
}
$outputDir = Split-Path -Parent $resolvedOutputPath
$archivePath = Join-Path $repoRoot ("db\baselines\archive\health_test_demo_baseline_{0}.sql" -f (Get-Date -Format 'yyyyMMdd_HHmmss'))

New-Item -ItemType Directory -Force -Path $outputDir | Out-Null
New-Item -ItemType Directory -Force -Path (Split-Path -Parent $archivePath) | Out-Null

$previousMysqlPwd = [System.Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
if (-not [string]::IsNullOrWhiteSpace($dbConfig.Password)) {
    [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $dbConfig.Password, 'Process')
}

try {
    Write-Step ("Exporting database '{0}' to {1}" -f $dbConfig.Database, $resolvedOutputPath)
    $dumpArgs = @(
        '--protocol=TCP',
        "--host=$($dbConfig.Host)",
        "--port=$($dbConfig.Port)",
        "--user=$($dbConfig.User)",
        '--default-character-set=utf8mb4',
        '--single-transaction',
        '--triggers',
        '--routines',
        '--events',
        '--set-gtid-purged=OFF',
        '--databases',
        $dbConfig.Database,
        "--result-file=$resolvedOutputPath"
    )
    & $mysqldumpPath @dumpArgs
    if ($LASTEXITCODE -ne 0) {
        throw "mysqldump failed with exit code $LASTEXITCODE."
    }
} finally {
    [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $previousMysqlPwd, 'Process')
}

$dumpFile = Get-Item -Path $resolvedOutputPath
if ($dumpFile.Length -le 0) {
    throw "Dump file is empty: $resolvedOutputPath"
}

if (-not $NoArchive) {
    Copy-Item -Path $resolvedOutputPath -Destination $archivePath -Force
    Write-Step ("Archived baseline to {0}" -f $archivePath)
}

Write-Step ("Baseline export complete ({0:N0} bytes)." -f $dumpFile.Length)
Write-Step ("Latest baseline: {0}" -f $resolvedOutputPath)
