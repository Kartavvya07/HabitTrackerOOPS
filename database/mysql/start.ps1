param([switch]$ShowKey)
$ErrorActionPreference = 'Stop'
$root = Join-Path $env:LOCALAPPDATA 'HabitTrackerServer'
$bin = Join-Path $root 'mysql-8.4.8-winx64\bin'
$data = Join-Path $root 'data'
$credentials = Join-Path $root 'credentials.xml'
$init = Join-Path $root 'bootstrap.sql'
function New-HabitSecret {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    return [BitConverter]::ToString($bytes).Replace('-', '')
}
function Read-HabitSecret($secret) {
    return [System.Net.NetworkCredential]::new('', $secret).Password
}
if (!(Test-Path $credentials)) {
    if (Test-Path $data) { throw 'Existing MySQL data requires its original credentials.' }
    $keys = @{}
    foreach ($name in 'Admin','User','Token') {
        $keys[$name] = ConvertTo-SecureString (New-HabitSecret) -AsPlainText -Force
    }
    $keys | Export-Clixml $credentials
}
$keys = Import-Clixml $credentials
if ($ShowKey) {
    Read-HabitSecret $keys.Token
    return
}
if (!(Test-Path $data)) {
    $schema = Get-Content -Raw (Join-Path $PSScriptRoot 'schema.sql')
    $schema = ($schema -replace '(?m)^--.*','') -replace '\s+', ' '
    $schema = $schema.Replace('; ', ";`n")
    @"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$(Read-HabitSecret $keys.Admin)';
CREATE DATABASE habit_tracker CHARACTER SET utf8mb4;
USE habit_tracker;
$schema
CREATE USER 'habit_api'@'127.0.0.1' IDENTIFIED BY '$(Read-HabitSecret $keys.User)';
GRANT SELECT, INSERT, DELETE ON habit_tracker.* TO 'habit_api'@'127.0.0.1';
"@ | Set-Content -Encoding ASCII $init
    & "$bin\mysqld.exe" --no-defaults --initialize-insecure "--datadir=$data"
    if ($LASTEXITCODE) { throw 'MySQL initialization failed. Check the data directory log.' }
}
if (!(Get-NetTCPConnection -LocalPort 3308 -State Listen -ErrorAction SilentlyContinue)) {
    $options = @('--no-defaults', "--datadir=`"$data`"", '--bind-address=127.0.0.1',
        '--port=3308', '--mysqlx=OFF', '--innodb-buffer-pool-size=64M', '--max-connections=20')
    if (Test-Path $init) { $options += "--init-file=`"$init`"" }
    $mysql = Start-Process "$bin\mysqld.exe" -ArgumentList $options -WindowStyle Hidden -PassThru
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        if ($mysql.HasExited) { throw 'MySQL stopped. Check the data directory log.' }
        if (Get-NetTCPConnection -LocalPort 3308 -State Listen -ErrorAction SilentlyContinue) { break }
        Start-Sleep -Seconds 1
    }
}
if (Get-NetTCPConnection -LocalPort 8787 -State Listen -ErrorAction SilentlyContinue) {
    Write-Output 'Port 8787 is already in use. Check the running API.'
    return
}
# Existing v4 installations need both focus tables before accepting sync.
$previousPassword = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = Read-HabitSecret $keys.Admin
    Get-Content -Raw (Join-Path $PSScriptRoot 'upgrade_v5.sql') |
        & "$bin\mysql.exe" --no-defaults --host=127.0.0.1 --port=3308 --user=root --ssl-mode=REQUIRED habit_tracker
    if ($LASTEXITCODE) { throw 'Focus table migration failed.' }
} finally {
    $env:MYSQL_PWD = $previousPassword
}
$libraries = @{
    'mysql.jar' = 'com/mysql/mysql-connector-j/9.3.0/mysql-connector-j-9.3.0.jar'
    'json.jar' = 'org/json/json/20250517/json-20250517.jar'
}
foreach ($file in $libraries.Keys) {
    $path = Join-Path $root $file
    if (!(Test-Path $path)) {
        Invoke-WebRequest -UseBasicParsing "https://repo.maven.apache.org/maven2/$($libraries[$file])" -OutFile "$path.part"
        Move-Item -LiteralPath "$path.part" -Destination $path
    }
}
& javac -cp "$root\*" -d $root (Join-Path $PSScriptRoot 'HabitServer.java')
if ($LASTEXITCODE) { throw 'Java compilation failed.' }
$env:HABIT_JDBC = 'jdbc:mysql://127.0.0.1:3308/habit_tracker?sslMode=REQUIRED&tinyInt1isBit=false'
$env:HABIT_USER = 'habit_api'
$env:HABIT_PASSWORD = Read-HabitSecret $keys.User
$env:HABIT_TOKEN = Read-HabitSecret $keys.Token
try {
    $api = Start-Process java -ArgumentList '-Xmx384m', '-cp', '".;*"', 'HabitServer' -WorkingDirectory $root -WindowStyle Hidden -PassThru -RedirectStandardError "$root\api.err" -RedirectStandardOutput "$root\api.log"
    Start-Sleep -Seconds 3
    if ($api.HasExited) { throw "Server failed. See $root\api.err" }
    if (Test-Path $init) { Remove-Item -LiteralPath $init }
    Write-Output 'Habit API started on 127.0.0.1:8787'
} finally {
    Remove-Item Env:HABIT_PASSWORD,Env:HABIT_TOKEN,Env:HABIT_USER,Env:HABIT_JDBC
}
