param(
    [switch]$SkipBuild,
    [switch]$Rebuild,
    [switch]$WatchVerifyCode,
    [switch]$NoWatchVerifyCode
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

if ($NoWatchVerifyCode) {
    $WatchVerifyCode = $false
}

$repoRoot = Split-Path -Parent $PSScriptRoot
$runtimeDir = Join-Path $repoRoot '.runtime'
$redisRuntimeFile = Join-Path $runtimeDir 'redis-runtime.json'
$localEnvFile = Join-Path $repoRoot '.env.health.local'
$mysqlSeedScript = Join-Path $repoRoot 'db\health_test.sql'
$mysqlCleanupScript = Join-Path $repoRoot 'db\health_test_cleanup_enriched_20260315.sql'
$mysqlMigrationsDir = Join-Path $repoRoot 'db\migrations'
$servicePorts = @{
    provider = 81
    backend = 82
    mobile = 84
}
$serviceJars = @{
    provider = Join-Path $repoRoot 'health_service_provider\target\health_service_provider-1.0-SNAPSHOT.jar'
    backend = Join-Path $repoRoot 'health_backend\target\health_backend-1.0-SNAPSHOT.jar'
    mobile = Join-Path $repoRoot 'health_mobile\target\health_mobile-1.0-SNAPSHOT.jar'
}
$isolatedRedisPortStart = 6380
$isolatedRedisPortEnd = 6390

function Write-Step([string]$message) {
    Write-Host "[health_boot] $message"
}

function Ensure-Directory([string]$path) {
    New-Item -ItemType Directory -Force -Path $path | Out-Null
}

function Get-DatabaseMigrationScripts() {
    if (-not (Test-Path $mysqlMigrationsDir)) {
        return @()
    }
    return @(Get-ChildItem -Path $mysqlMigrationsDir -Filter '*.sql' -File |
        Sort-Object Name |
        Select-Object -ExpandProperty FullName)
}

function Watch-MobileVerifyCodeLog() {
    $mobileLog = Join-Path $runtimeDir 'mobile.start.out.log'
    if (-not (Test-Path $mobileLog)) {
        Write-Step "Verify-code log not found: $mobileLog"
        return
    }
    Write-Step 'Watching mobile verify codes in current window. Press Ctrl+C to stop watching.'
    Write-Step ("Watching log file: $mobileLog")
    Get-Content $mobileLog -Tail 0 -Wait | ForEach-Object {
        $line = $_
        if ($line -match '\[verify-code\]' -or $line -match 'ERROR' -or $line -match 'Exception') {
            Write-Host $line
        }
    }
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
        if ($key.Length -eq 0) {
            continue
        }
        $value = $parts[1].Trim()
        [System.Environment]::SetEnvironmentVariable($key, $value, 'Process')
    }
}

function Resolve-CommandPath([string]$commandName) {
    $command = Get-Command $commandName -ErrorAction SilentlyContinue
    if ($command) {
        return $command.Source
    }
    return $null
}

function Get-JavaPath() {
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    $jdkCandidates = @(
        'C:\Program Files\Java\jdk1.8.0_202\bin\java.exe',
        'C:\Program Files\Java\jdk-17\bin\java.exe'
    )
    foreach ($candidate in $jdkCandidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    $javaPath = Resolve-CommandPath 'java'
    if (-not $javaPath) {
        throw 'java not found. Install JDK and configure JAVA_HOME or PATH.'
    }
    return $javaPath
}

function Get-MavenPath() {
    $mavenPath = Resolve-CommandPath 'mvn'
    if ($mavenPath) {
        return $mavenPath
    }
    $candidates = @(
        'D:\JavawebTools\apache-maven-3.6.3\bin\mvn.cmd',
        'D:\Tools\apache-maven-3.9.9\bin\mvn.cmd',
        'D:\JavaLibrary\apache-maven-3.6.3\bin\mvn.cmd'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    throw 'mvn not found. Install Maven and configure PATH.'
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

function Get-MySqlClientPath() {
    if ($env:HEALTH_MYSQL_CLI -and (Test-Path $env:HEALTH_MYSQL_CLI)) {
        return $env:HEALTH_MYSQL_CLI
    }
    $mysqlCli = Resolve-CommandPath 'mysql'
    if ($mysqlCli) {
        return $mysqlCli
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
    return $null
}

function Get-MySqlServerPath() {
    if ($env:HEALTH_MYSQL_SERVER -and (Test-Path $env:HEALTH_MYSQL_SERVER)) {
        return $env:HEALTH_MYSQL_SERVER
    }
    $mysqlServer = Resolve-CommandPath 'mysqld'
    if ($mysqlServer) {
        return $mysqlServer
    }
    $candidates = @(
        'D:\JavawebTools\mysql-8.0.42-winx64\bin\mysqld.exe',
        'D:\JavawebTools\mysql\bin\mysqld.exe',
        'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe',
        'C:\mysql\bin\mysqld.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    return $null
}

function Get-MySqlConfigPath() {
    if ($env:HEALTH_MYSQL_INI -and (Test-Path $env:HEALTH_MYSQL_INI)) {
        return $env:HEALTH_MYSQL_INI
    }
    $candidates = @(
        'D:\JavawebTools\mysql-8.0.42-winx64\my.ini',
        'D:\JavawebTools\mysql\my.ini',
        'C:\Program Files\MySQL\MySQL Server 8.0\my.ini',
        'C:\mysql\my.ini'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    return $null
}

function Get-MySqlServiceCandidates() {
    $candidates = @()
    if ($env:HEALTH_MYSQL_SERVICE) {
        $candidates += $env:HEALTH_MYSQL_SERVICE.Trim()
    }
    $candidates += @('MySQL80', 'MySQL', 'mysql')
    return $candidates | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | Select-Object -Unique
}

function Get-ZooKeeperServiceCandidates() {
    $candidates = @()
    if ($env:HEALTH_ZK_SERVICE) {
        $candidates += $env:HEALTH_ZK_SERVICE.Trim()
    }
    $candidates += @('ZooKeeper', 'zookeeper', 'zkServer')
    return $candidates | Where-Object { -not [string]::IsNullOrWhiteSpace($_) } | Select-Object -Unique
}

function Get-ZooKeeperStartPath() {
    if ($env:HEALTH_ZK_START_CMD -and (Test-Path $env:HEALTH_ZK_START_CMD)) {
        return $env:HEALTH_ZK_START_CMD
    }
    $candidates = @(
        'D:\Tools\apache-zookeeper-3.9.3-bin\bin\zkServer.cmd',
        'D:\Tools\apache-zookeeper\bin\zkServer.cmd',
        'C:\zookeeper\bin\zkServer.cmd'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    return $null
}

function New-MySqlArguments([hashtable]$dbConfig, [string]$databaseName = '') {
    $args = @(
        '--protocol=TCP',
        ('-h' + $dbConfig.Host),
        ('-P' + $dbConfig.Port),
        ('-u' + $dbConfig.User),
        '--default-character-set=utf8mb4'
    )
    if (-not [string]::IsNullOrWhiteSpace($databaseName)) {
        $args += $databaseName
    }
    return $args
}

function Invoke-MySqlProcess([hashtable]$dbConfig, [string[]]$arguments, [string]$stdinText = '', [switch]$UseStdin) {
    $mysqlCli = Get-MySqlClientPath
    if (-not $mysqlCli) {
        throw 'mysql client not found. Install MySQL client or set HEALTH_MYSQL_CLI.'
    }

    $previousMysqlPwd = [System.Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
    $nativePrefVar = Get-Variable -Name PSNativeCommandUseErrorActionPreference -ErrorAction SilentlyContinue
    $nativePrefExists = ($null -ne $nativePrefVar)
    $previousNativePref = $false
    if ($nativePrefExists) {
        $previousNativePref = [bool]$nativePrefVar.Value
        $script:PSNativeCommandUseErrorActionPreference = $false
    }

    if (-not [string]::IsNullOrWhiteSpace($dbConfig.Password)) {
        [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $dbConfig.Password, 'Process')
    }

    try {
        if ($UseStdin) {
            $output = $stdinText | & $mysqlCli @arguments 2>&1
        } else {
            $output = & $mysqlCli @arguments 2>&1
        }
        return @{
            ExitCode = $LASTEXITCODE
            Output = ($output | Out-String).Trim()
        }
    } finally {
        if ([string]::IsNullOrWhiteSpace($previousMysqlPwd)) {
            [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $null, 'Process')
        } else {
            [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $previousMysqlPwd, 'Process')
        }
        if ($nativePrefExists) {
            $script:PSNativeCommandUseErrorActionPreference = $previousNativePref
        }
    }
}

function Test-MySqlReady([hashtable]$dbConfig) {
    $mysqlCli = Get-MySqlClientPath
    if (-not $mysqlCli) {
        return (Test-TcpPort -hostName $dbConfig.Host -portNumber $dbConfig.Port -timeoutMs 1500)
    }
    $args = New-MySqlArguments -dbConfig $dbConfig
    $args += @('--batch', '--skip-column-names', '-e', 'SELECT 1;')
    $result = Invoke-MySqlProcess -dbConfig $dbConfig -arguments $args
    return ($result.ExitCode -eq 0)
}

function Invoke-MySqlQuery([hashtable]$dbConfig, [string]$query, [string]$databaseName = '') {
    $args = New-MySqlArguments -dbConfig $dbConfig -databaseName $databaseName
    $args += @('--batch', '--skip-column-names', '-e', $query)
    $result = Invoke-MySqlProcess -dbConfig $dbConfig -arguments $args
    if ($result.ExitCode -ne 0) {
        throw ("MySQL query failed: " + $result.Output)
    }
    return $result.Output
}

function Invoke-MySqlScript([hashtable]$dbConfig, [string]$scriptPath) {
    if (-not (Test-Path $scriptPath)) {
        throw "Missing SQL script: $scriptPath"
    }
    $mysqlCli = Get-MySqlClientPath
    if (-not $mysqlCli) {
        throw 'mysql client not found. Install MySQL client or set HEALTH_MYSQL_CLI.'
    }
    $args = New-MySqlArguments -dbConfig $dbConfig -databaseName $dbConfig.Database
    $argumentString = ($args | ForEach-Object {
        if ($_ -match '\s') { '"' + $_ + '"' } else { $_ }
    }) -join ' '

    $previousMysqlPwd = [System.Environment]::GetEnvironmentVariable('MYSQL_PWD', 'Process')
    if (-not [string]::IsNullOrWhiteSpace($dbConfig.Password)) {
        [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $dbConfig.Password, 'Process')
    }

    try {
        $command = '"' + $mysqlCli + '" ' + $argumentString + ' < "' + $scriptPath + '"'
        $output = & cmd.exe /c $command 2>&1
        if ($LASTEXITCODE -ne 0) {
            throw ("MySQL script failed for {0}: {1}" -f $scriptPath, (($output | Out-String).Trim()))
        }
    } finally {
        if ([string]::IsNullOrWhiteSpace($previousMysqlPwd)) {
            [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $null, 'Process')
        } else {
            [System.Environment]::SetEnvironmentVariable('MYSQL_PWD', $previousMysqlPwd, 'Process')
        }
    }
}

function Try-Start-WindowsService([string[]]$serviceNames, [string]$label) {
    foreach ($serviceName in $serviceNames) {
        try {
            $service = Get-Service -Name $serviceName -ErrorAction Stop
        } catch {
            continue
        }
        if ($service.Status -ne 'Running') {
            Write-Step ("Starting $label service: $serviceName")
            Microsoft.PowerShell.Management\Start-Service -Name $serviceName -ErrorAction Stop
            $service.WaitForStatus('Running', [TimeSpan]::FromSeconds(20))
        }
        return $true
    }
    return $false
}

function Start-MySqlStandalone() {
    $mysqld = Get-MySqlServerPath
    if (-not $mysqld) {
        throw 'mysqld not found. Install MySQL or set HEALTH_MYSQL_SERVER.'
    }
    $myIni = Get-MySqlConfigPath
    if (-not $myIni) {
        throw 'my.ini not found. Set HEALTH_MYSQL_INI or install MySQL to a supported path.'
    }
    $stdoutLog = Join-Path $runtimeDir 'mysql.start.out.log'
    $stderrLog = Join-Path $runtimeDir 'mysql.start.err.log'
    Remove-Item $stdoutLog, $stderrLog -Force -ErrorAction SilentlyContinue
    Write-Step ("Starting MySQL via mysqld: $mysqld")
    Start-Process -FilePath $mysqld `
        -ArgumentList ("--defaults-file=$myIni"), '--console' `
        -WorkingDirectory (Split-Path -Parent $mysqld) `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdoutLog `
        -RedirectStandardError $stderrLog | Out-Null
}

function Start-ZooKeeperStandalone() {
    $zkServer = Get-ZooKeeperStartPath
    if (-not $zkServer) {
        throw 'zkServer.cmd not found. Install Zookeeper or set HEALTH_ZK_START_CMD.'
    }
    $stdoutLog = Join-Path $runtimeDir 'zookeeper.start.out.log'
    $stderrLog = Join-Path $runtimeDir 'zookeeper.start.err.log'
    Remove-Item $stdoutLog, $stderrLog -Force -ErrorAction SilentlyContinue
    $command = 'set SERVER_JVMFLAGS=-Dzookeeper.extendedTypesEnabled=true && "' + $zkServer + '"'
    Write-Step ("Starting Zookeeper via script: $zkServer")
    Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/c', $command `
        -WorkingDirectory (Split-Path -Parent $zkServer) `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdoutLog `
        -RedirectStandardError $stderrLog | Out-Null
}

function Ensure-MySqlReady() {
    $dbConfig = Get-DatabaseConfig
    if (Test-MySqlReady -dbConfig $dbConfig) {
        Write-Step ("MySQL ready: {0}:{1}" -f $dbConfig.Host, $dbConfig.Port)
        return $dbConfig
    }
    if (-not (Try-Start-WindowsService -serviceNames (Get-MySqlServiceCandidates) -label 'MySQL')) {
        Start-MySqlStandalone
    }
    $deadline = (Get-Date).AddSeconds(45)
    do {
        Start-Sleep -Seconds 2
        if (Test-MySqlReady -dbConfig $dbConfig) {
            Write-Step ("MySQL ready: {0}:{1}" -f $dbConfig.Host, $dbConfig.Port)
            return $dbConfig
        }
    } while ((Get-Date) -lt $deadline)
    throw ("MySQL is not ready: {0}:{1}" -f $dbConfig.Host, $dbConfig.Port)
}

function Ensure-ZooKeeperReady() {
    $zkHost = if ($env:HEALTH_ZK_HOST) { $env:HEALTH_ZK_HOST } else { '127.0.0.1' }
    $zkPort = if ($env:HEALTH_ZK_PORT) { [int]$env:HEALTH_ZK_PORT } else { 2181 }
    if (Test-TcpPort -hostName $zkHost -portNumber $zkPort -timeoutMs 1500) {
        Write-Step ("Zookeeper ready: ${zkHost}:${zkPort}")
        return
    }
    if (-not (Try-Start-WindowsService -serviceNames (Get-ZooKeeperServiceCandidates) -label 'Zookeeper')) {
        Start-ZooKeeperStandalone
    }
    $deadline = (Get-Date).AddSeconds(45)
    do {
        Start-Sleep -Seconds 2
        if (Test-TcpPort -hostName $zkHost -portNumber $zkPort -timeoutMs 1500) {
            Write-Step ("Zookeeper ready: ${zkHost}:${zkPort}")
            return
        }
    } while ((Get-Date) -lt $deadline)
    throw ("Zookeeper is not ready: ${zkHost}:${zkPort}")
}

function Ensure-DatabaseReady([hashtable]$dbConfig) {
    $createDbSql = "CREATE DATABASE IF NOT EXISTS ``$($dbConfig.Database)`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
    Invoke-MySqlQuery -dbConfig $dbConfig -query $createDbSql | Out-Null

    $tableCheckSql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$($dbConfig.Database)' AND table_name = 't_member';"
    $tableCountRaw = Invoke-MySqlQuery -dbConfig $dbConfig -query $tableCheckSql
    $tableCount = 0
    [void][int]::TryParse(($tableCountRaw.Trim()), [ref]$tableCount)

    if ($Rebuild) {
        Write-Step ("Rebuilding database: $($dbConfig.Database)")
        $dropCreateSql = @"
DROP DATABASE IF EXISTS ``$($dbConfig.Database)``;
CREATE DATABASE ``$($dbConfig.Database)`` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
"@
        Invoke-MySqlQuery -dbConfig $dbConfig -query $dropCreateSql | Out-Null
        $tableCount = 0
    }

    $seeded = $false
    if ($tableCount -eq 0) {
        Write-Step ("Importing base database seed: $mysqlSeedScript")
        Invoke-MySqlScript -dbConfig $dbConfig -scriptPath $mysqlSeedScript
        if (Test-Path $mysqlCleanupScript) {
            Write-Step ("Applying database cleanup/enrichment: $mysqlCleanupScript")
            Invoke-MySqlScript -dbConfig $dbConfig -scriptPath $mysqlCleanupScript
        }
        $seeded = $true
    }
    else {
        Write-Step ("Base database detected: $($dbConfig.Database)")
    }

    if ($seeded -or $Rebuild) {
        foreach ($migrationScript in (Get-DatabaseMigrationScripts)) {
            Write-Step ("Applying database migration: $migrationScript")
            Invoke-MySqlScript -dbConfig $dbConfig -scriptPath $migrationScript
        }
    } else {
        Write-Step 'Skipping automatic migration replay for existing database'
    }
    Write-Step ("Database ready: $($dbConfig.Database)")
}

function Get-RedisCliPath() {
    if ($env:HEALTH_REDIS_CLI -and (Test-Path $env:HEALTH_REDIS_CLI)) {
        return $env:HEALTH_REDIS_CLI
    }
    $redisCli = Resolve-CommandPath 'redis-cli'
    if ($redisCli) {
        return $redisCli
    }
    $candidates = @(
        (Join-Path $repoRoot 'runtime\redis\redis-cli.exe'),
        (Join-Path $repoRoot 'tools\redis\redis-cli.exe'),
        (Join-Path $repoRoot 'redis\redis-cli.exe'),
        'D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service\redis-cli.exe',
        'C:\Program Files\Redis\redis-cli.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    return $null
}

function Get-RedisServerPath() {
    if ($env:HEALTH_REDIS_SERVER -and (Test-Path $env:HEALTH_REDIS_SERVER)) {
        return $env:HEALTH_REDIS_SERVER
    }
    $redisServer = Resolve-CommandPath 'redis-server'
    if ($redisServer) {
        return $redisServer
    }
    $candidates = @(
        (Join-Path $repoRoot 'runtime\redis\redis-server.exe'),
        (Join-Path $repoRoot 'tools\redis\redis-server.exe'),
        (Join-Path $repoRoot 'redis\redis-server.exe'),
        'D:\JavawebTools\Redis-8.0.1-Windows-x64-msys2-with-Service\redis-server.exe',
        'C:\Program Files\Redis\redis-server.exe'
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            return $candidate
        }
    }
    return $null
}

function Test-TcpPort([string]$hostName, [int]$portNumber, [int]$timeoutMs = 1500) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect($hostName, $portNumber, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne($timeoutMs, $false)) {
            return $false
        }
        $client.EndConnect($async) | Out-Null
        return $true
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Test-RedisAuth([string]$hostName, [int]$portNumber, [string]$password) {
    if (-not (Test-TcpPort -hostName $hostName -portNumber $portNumber -timeoutMs 1500)) {
        return $false
    }
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $client.Connect($hostName, $portNumber)
        $stream = $client.GetStream()
        $stream.ReadTimeout = 2000
        $stream.WriteTimeout = 2000

        if (-not [string]::IsNullOrWhiteSpace($password)) {
            $authCommand = '*2' + "`r`n" +
                '$4' + "`r`n" + 'AUTH' + "`r`n" +
                ('$' + $password.Length) + "`r`n" + $password + "`r`n"
            $authBytes = [System.Text.Encoding]::UTF8.GetBytes($authCommand)
            $stream.Write($authBytes, 0, $authBytes.Length)
            $buffer = New-Object byte[] 256
            $authLength = $stream.Read($buffer, 0, $buffer.Length)
            if ($authLength -le 0) {
                return $false
            }
            $authReply = [System.Text.Encoding]::UTF8.GetString($buffer, 0, $authLength)
            if (-not $authReply.StartsWith('+OK')) {
                return $false
            }
        }

        $pingCommand = '*1' + "`r`n" + '$4' + "`r`n" + 'PING' + "`r`n"
        $pingBytes = [System.Text.Encoding]::UTF8.GetBytes($pingCommand)
        $stream.Write($pingBytes, 0, $pingBytes.Length)
        $pingBuffer = New-Object byte[] 256
        $pingLength = $stream.Read($pingBuffer, 0, $pingBuffer.Length)
        if ($pingLength -le 0) {
            return $false
        }
        $pingReply = [System.Text.Encoding]::UTF8.GetString($pingBuffer, 0, $pingLength)
        return $pingReply.StartsWith('+PONG')
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Get-IsolatedRedisTarget([string]$password) {
    for ($port = $isolatedRedisPortStart; $port -le $isolatedRedisPortEnd; $port++) {
        if (Test-RedisAuth -hostName '127.0.0.1' -portNumber $port -password $password) {
            return @{
                Port = $port
                Reuse = $true
            }
        }
        if (-not (Test-TcpPort -hostName '127.0.0.1' -portNumber $port -timeoutMs 800)) {
            return @{
                Port = $port
                Reuse = $false
            }
        }
    }
    throw "No isolated Redis port available between ${isolatedRedisPortStart}-${isolatedRedisPortEnd}."
}

function Save-RedisRuntimeInfo([hashtable]$info) {
    $json = $info | ConvertTo-Json -Depth 4
    Set-Content -Path $redisRuntimeFile -Value $json -Encoding UTF8
}

function Start-IsolatedRedis([int]$port, [string]$password) {
    $redisServer = Get-RedisServerPath
    if (-not $redisServer) {
        throw 'redis-server not found. Install Redis or set HEALTH_REDIS_SERVER.'
    }

    $stdoutLog = Join-Path $runtimeDir ('redis-' + $port + '.out.log')
    $stderrLog = Join-Path $runtimeDir ('redis-' + $port + '.err.log')
    $redisDir = Join-Path $runtimeDir ('redis-' + $port)
    $redisConfig = Join-Path $redisDir 'redis-health.conf'
    Ensure-Directory $redisDir
    Remove-Item $stdoutLog, $stderrLog, $redisConfig -Force -ErrorAction SilentlyContinue

    $configLines = @(
        "port $port",
        'bind 127.0.0.1',
        'protected-mode yes',
        'save ""',
        'appendonly no',
        'dir .'
    )
    if (-not [string]::IsNullOrWhiteSpace($password)) {
        $configLines += ('requirepass "' + $password + '"')
    }
    Set-Content -Path $redisConfig -Value $configLines -Encoding ASCII

    Write-Step ("Starting isolated Redis via: $redisServer")
    $proc = Start-Process -FilePath $redisServer `
        -ArgumentList 'redis-health.conf' `
        -WorkingDirectory $redisDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdoutLog `
        -RedirectStandardError $stderrLog `
        -PassThru

    $deadline = (Get-Date).AddSeconds(20)
    do {
        Start-Sleep -Milliseconds 600
        if (Test-RedisAuth -hostName '127.0.0.1' -portNumber $port -password $password) {
            Save-RedisRuntimeInfo @{
                Managed = $true
                Mode = 'windows'
                Port = $port
                Password = $password
                ProcessId = $proc.Id
            }
            Write-Step ("Redis ready: 127.0.0.1:$port (isolated)")
            return @{
                Host = '127.0.0.1'
                Port = $port
                Password = $password
            }
        }
    } while ((Get-Date) -lt $deadline)

    $outTail = if (Test-Path $stdoutLog) { (Get-Content $stdoutLog -Tail 40) -join [Environment]::NewLine } else { '' }
    $errTail = if (Test-Path $stderrLog) { (Get-Content $stderrLog -Tail 40) -join [Environment]::NewLine } else { '' }
    throw "Redis failed to start on port $port.`nstdout:`n$outTail`n`nstderr:`n$errTail"
}

function Ensure-RedisReady() {
    $redisHost = if ($env:HEALTH_REDIS_HOST) { $env:HEALTH_REDIS_HOST } else { '127.0.0.1' }
    $port = if ($env:HEALTH_REDIS_PORT) { [int]$env:HEALTH_REDIS_PORT } else { 6379 }
    $password = if ($env:HEALTH_REDIS_PASSWORD) { $env:HEALTH_REDIS_PASSWORD } else { '123456' }

    if (Test-RedisAuth -hostName $redisHost -portNumber $port -password $password) {
        Write-Step ("Redis ready: ${redisHost}:${port}")
        Remove-Item $redisRuntimeFile -Force -ErrorAction SilentlyContinue
        return @{
            Host = $redisHost
            Port = $port
            Password = $password
        }
    }

    Write-Step ("Redis ${redisHost}:${port} unavailable or password mismatch; starting isolated Redis")
    $target = Get-IsolatedRedisTarget -password $password
    if ($target.Reuse) {
        Save-RedisRuntimeInfo @{
            Managed = $false
            Mode = 'reuse'
            Port = $target.Port
            Password = $password
        }
        Write-Step ("Redis ready: 127.0.0.1:$($target.Port) (reused isolated instance)")
        return @{
            Host = '127.0.0.1'
            Port = $target.Port
            Password = $password
        }
    }

    return Start-IsolatedRedis -port $target.Port -password $password
}

function Ensure-PortReady([string]$name, [int]$port) {
    $deadline = (Get-Date).AddSeconds(90)
    do {
        Start-Sleep -Seconds 2
        if (Test-TcpPort -hostName '127.0.0.1' -portNumber $port -timeoutMs 1500) {
            Write-Step ("$name ready: 127.0.0.1:$port")
            return
        }
    } while ((Get-Date) -lt $deadline)
    throw "$name failed to open port $port"
}

function Ensure-ExternalPort([string]$name, [string]$hostName, [int]$port) {
    if (-not (Test-TcpPort -hostName $hostName -portNumber $port -timeoutMs 2000)) {
        throw "$name is not ready: ${hostName}:${port}"
    }
    Write-Step ("$name ready: ${hostName}:${port}")
}

function Stop-ServiceListeners() {
    $ports = $servicePorts.Values
    $listeners = @(Get-NetTCPConnection -State Listen -LocalPort $ports -ErrorAction SilentlyContinue |
        Select-Object LocalPort, OwningProcess -Unique |
        Sort-Object LocalPort)
    if ($listeners.Count) {
        Write-Step 'Releasing existing listeners on 81/82/84'
        foreach ($listener in $listeners) {
            try {
                Stop-Process -Id $listener.OwningProcess -Force -ErrorAction Stop
            } catch {
                Write-Step ("Failed to stop process $($listener.OwningProcess) on port $($listener.LocalPort): $($_.Exception.Message)")
                throw
            }
        }
        Start-Sleep -Seconds 2
    }
}

function Start-AppService([string]$name, [string]$jarPath, [string]$javaPath, [hashtable]$redisInfo) {
    $moduleDir = Split-Path -Parent (Split-Path -Parent $jarPath)
    $stdoutLog = Join-Path $runtimeDir ($name + '.start.out.log')
    $stderrLog = Join-Path $runtimeDir ($name + '.start.err.log')
    Remove-Item $stdoutLog, $stderrLog -Force -ErrorAction SilentlyContinue
    $deepseekApiKey = [System.Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'Process')
    $deepseekApiBaseUrl = [System.Environment]::GetEnvironmentVariable('DEEPSEEK_API_BASE_URL', 'Process')
    $deepseekModel = [System.Environment]::GetEnvironmentVariable('DEEPSEEK_MODEL', 'Process')
    $backupApiKey = [System.Environment]::GetEnvironmentVariable('AI_BACKUP_API_KEY', 'Process')
    $backupApiBaseUrl = [System.Environment]::GetEnvironmentVariable('AI_BACKUP_API_BASE_URL', 'Process')
    $backupModel = [System.Environment]::GetEnvironmentVariable('AI_BACKUP_MODEL', 'Process')
    $aiRateLimit = [System.Environment]::GetEnvironmentVariable('AI_RATE_LIMIT_PER_MIN', 'Process')
    $showVerifyCode = [System.Environment]::GetEnvironmentVariable('HEALTH_DEV_SHOW_VERIFY_CODE', 'Process')

    $command = 'set "HEALTH_REDIS_HOST=' + $redisInfo.Host + '"' +
        ' && set "HEALTH_REDIS_PORT=' + $redisInfo.Port + '"' +
        ' && set "HEALTH_REDIS_PASSWORD=' + $redisInfo.Password + '"' +
        ' && set "DEEPSEEK_API_KEY=' + $deepseekApiKey + '"' +
        ' && set "DEEPSEEK_API_BASE_URL=' + $deepseekApiBaseUrl + '"' +
        ' && set "DEEPSEEK_MODEL=' + $deepseekModel + '"' +
        ' && set "AI_BACKUP_API_KEY=' + $backupApiKey + '"' +
        ' && set "AI_BACKUP_API_BASE_URL=' + $backupApiBaseUrl + '"' +
        ' && set "AI_BACKUP_MODEL=' + $backupModel + '"' +
        ' && set "AI_RATE_LIMIT_PER_MIN=' + $aiRateLimit + '"' +
        ' && set "HEALTH_DEV_SHOW_VERIFY_CODE=' + $showVerifyCode + '"' +
        ' && "' + $javaPath + '"' +
        ' "-Ddeepseek.api.key=' + $deepseekApiKey + '"' +
        ' "-Ddeepseek.api.base-url=' + $deepseekApiBaseUrl + '"' +
        ' "-Ddeepseek.model=' + $deepseekModel + '"' +
        ' "-Dhealth.dev.show-verify-code=' + $showVerifyCode + '"' +
        ' -jar "' + $jarPath + '"'

    Write-Step ("Starting $name")
    Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/c', $command `
        -WorkingDirectory $moduleDir `
        -WindowStyle Hidden `
        -RedirectStandardOutput $stdoutLog `
        -RedirectStandardError $stderrLog | Out-Null
}

Ensure-Directory $runtimeDir
Import-LocalEnvFile -path $localEnvFile
if (-not [System.Environment]::GetEnvironmentVariable('HEALTH_DEV_SHOW_VERIFY_CODE', 'Process')) {
    [System.Environment]::SetEnvironmentVariable('HEALTH_DEV_SHOW_VERIFY_CODE', 'true', 'Process')
}

$javaPath = Get-JavaPath
$mavenPath = Get-MavenPath
Write-Step ("Java: $javaPath")
Write-Step ("Maven: $mavenPath")
$deepseekApiKey = [System.Environment]::GetEnvironmentVariable('DEEPSEEK_API_KEY', 'Process')
Write-Step ("DeepSeek key: " + $(if ([string]::IsNullOrWhiteSpace($deepseekApiKey)) { 'missing' } else { 'configured' }))

$dbConfig = Ensure-MySqlReady
Ensure-DatabaseReady -dbConfig $dbConfig
Ensure-ZooKeeperReady
$redisInfo = Ensure-RedisReady
Write-Step ("Redis target: {0}:{1}" -f $redisInfo.Host, $redisInfo.Port)

$missing = $false
foreach ($jarPath in $serviceJars.Values) {
    if (-not (Test-Path $jarPath)) {
        $missing = $true
    }
}

$shouldBuild = $Rebuild -or (-not $SkipBuild -and $missing)

if ($shouldBuild) {
    Stop-ServiceListeners
    Write-Step 'Building project jars via mvn -DskipTests install'
    $buildLog = Join-Path $runtimeDir 'maven.build.log'
    Remove-Item $buildLog -Force -ErrorAction SilentlyContinue
    Push-Location $repoRoot
    try {
        & $mavenPath '-DskipTests' 'install' 2>&1 | Tee-Object -FilePath $buildLog
        $buildExitCode = $LASTEXITCODE
        if ($buildExitCode -ne 0) {
            throw "mvn build failed, see $buildLog"
        }
    } finally {
        Pop-Location
    }
}

foreach ($jarPath in $serviceJars.Values) {
    if (-not (Test-Path $jarPath)) {
        throw "Missing jar: $jarPath. Run mvn -DskipTests install first."
    }
}

if (-not $shouldBuild) {
    Stop-ServiceListeners
}

Start-AppService -name 'provider' -jarPath $serviceJars.provider -javaPath $javaPath -redisInfo $redisInfo
Ensure-PortReady -name 'provider' -port $servicePorts.provider

Start-AppService -name 'backend' -jarPath $serviceJars.backend -javaPath $javaPath -redisInfo $redisInfo
Ensure-PortReady -name 'backend' -port $servicePorts.backend

Start-AppService -name 'mobile' -jarPath $serviceJars.mobile -javaPath $javaPath -redisInfo $redisInfo
Ensure-PortReady -name 'mobile' -port $servicePorts.mobile

Write-Step ("Runtime logs: $runtimeDir")
Write-Step 'Backend: http://127.0.0.1:82/login.html'
Write-Step 'Mobile:  http://127.0.0.1:84/pages/login.html'

if ($WatchVerifyCode) {
    Watch-MobileVerifyCodeLog
}
