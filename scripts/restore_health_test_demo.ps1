param(
    [string]$DumpPath,
    [bool]$Recreate = $true
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$repoRoot = Split-Path -Parent $PSScriptRoot
$defaultDumpPath = Join-Path $repoRoot 'db\baselines\health_test_demo_baseline_latest.sql'
$localEnvFile = Join-Path $repoRoot '.env.health.local'

function Write-Step([string]$message) {
    Write-Host "[restore-demo] $message"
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

function Get-MySqlClientPath() {
    if ($env:HEALTH_MYSQL_CLI -and (Test-Path $env:HEALTH_MYSQL_CLI)) {
        return $env:HEALTH_MYSQL_CLI
    }
    $mysqlPath = Resolve-CommandPath 'mysql'
    if ($mysqlPath) {
        return $mysqlPath
    }
    $candidates = @(
        'D:\JavawebTools\mysql-8.0.42-winx64\bin\mysql.exe',
        'D:\JavawebTools\mysql\bin\mysql.exe',
        'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe',
        'C:\mysql\bin\mysql.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    throw 'mysql client not found. Install the MySQL client or set HEALTH_MYSQL_CLI.'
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

function Invoke-MySqlText([string]$mysqlPath, [hashtable]$dbConfig, [string]$sql) {
    $args = @(
        '--protocol=TCP',
        "--host=$($dbConfig.Host)",
        "--port=$($dbConfig.Port)",
        "--user=$($dbConfig.User)",
        '--default-character-set=utf8mb4',
        '--batch',
        '--skip-column-names',
        '--execute',
        $sql
    )
    $result = & $mysqlPath @args
    if ($LASTEXITCODE -ne 0) {
        throw "mysql command failed with exit code $LASTEXITCODE."
    }
    return $result
}

Import-LocalEnvFile -path $localEnvFile

$dbConfig = Get-DatabaseConfig
$mysqlPath = Get-MySqlClientPath
$resolvedDumpPath = if ([string]::IsNullOrWhiteSpace($DumpPath)) {
    [System.IO.Path]::GetFullPath($defaultDumpPath)
} else {
    [System.IO.Path]::GetFullPath($DumpPath)
}

if (-not (Test-Path $resolvedDumpPath)) {
    throw "Dump file not found: $resolvedDumpPath"
}

$previousMysqlPwd = [System.Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
if (-not [string]::IsNullOrWhiteSpace($dbConfig.Password)) {
    [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $dbConfig.Password, 'Process')
}

try {
    if ($Recreate) {
        Write-Step ("Dropping and recreating database '{0}'" -f $dbConfig.Database)
        Invoke-MySqlText -mysqlPath $mysqlPath -dbConfig $dbConfig -sql ("DROP DATABASE IF EXISTS `{0}`; CREATE DATABASE `{0}` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;" -f $dbConfig.Database) | Out-Null
    }

    Write-Step ("Importing baseline from {0}" -f $resolvedDumpPath)
    $importArgs = @(
        '--protocol=TCP',
        "--host=$($dbConfig.Host)",
        "--port=$($dbConfig.Port)",
        "--user=$($dbConfig.User)",
        '--default-character-set=utf8mb4'
    )
    $quotedMysql = '"' + $mysqlPath + '"'
    $quotedDump = '"' + $resolvedDumpPath + '"'
    $commandLine = ($quotedMysql + ' ' + ($importArgs -join ' ') + ' < ' + $quotedDump)
    & cmd.exe /c $commandLine
    if ($LASTEXITCODE -ne 0) {
        throw "mysql import failed with exit code $LASTEXITCODE."
    }

    $incrementalMigrations = @(
        Get-ChildItem -Path (Join-Path $repoRoot 'db\migrations') -File -ErrorAction SilentlyContinue |
            Where-Object { $_.Name -match '_v[23]_' -and $_.Extension -eq '.sql' } |
            Sort-Object Name
    )
    foreach ($mig in $incrementalMigrations) {
        Write-Step ("Applying incremental migration: {0}" -f $mig.Name)
        $migArgs = $importArgs + @($dbConfig.Database)
        $migCmd = ($quotedMysql + ' ' + ($migArgs -join ' ') + ' < "' + $mig.FullName + '"')
        & cmd.exe /c $migCmd
        if ($LASTEXITCODE -ne 0) {
            throw ("Incremental migration failed for {0} with exit code {1}." -f $mig.Name, $LASTEXITCODE)
        }
    }

    $validationChecks = @(
        @{ Name = 'backend admin account'; Sql = "SELECT COUNT(*) FROM $($dbConfig.Database).t_user WHERE username='admin'" ; Minimum = 1 },
        @{ Name = 'demo mobile account'; Sql = "SELECT COUNT(*) FROM $($dbConfig.Database).t_member WHERE email='demo_member@health.test'" ; Minimum = 1 },
        @{ Name = 'appointment code samples'; Sql = "SELECT COUNT(*) FROM $($dbConfig.Database).t_order WHERE appointmentCode IS NOT NULL AND appointmentCode <> ''" ; Minimum = 1 },
        @{ Name = 'demo reports'; Sql = "SELECT COUNT(*) FROM $($dbConfig.Database).t_health_report WHERE member_id=82" ; Minimum = 1 },
        @{ Name = 'urgent consult session'; Sql = "SELECT COUNT(*) FROM $($dbConfig.Database).t_consult_session WHERE ticket_no='CS202603210082U'" ; Minimum = 1 }
    )

    foreach ($check in $validationChecks) {
        $result = Invoke-MySqlText -mysqlPath $mysqlPath -dbConfig $dbConfig -sql $check.Sql
        $count = [int]($result | Select-Object -First 1)
        if ($count -lt $check.Minimum) {
            throw ("Validation failed for {0}: expected at least {1}, got {2}" -f $check.Name, $check.Minimum, $count)
        }
        Write-Step ("Validated {0}: {1}" -f $check.Name, $count)
    }
} finally {
    [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $previousMysqlPwd, 'Process')
}

Write-Step 'Demo baseline restore complete.'
