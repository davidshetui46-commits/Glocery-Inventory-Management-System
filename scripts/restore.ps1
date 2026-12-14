[CmdletBinding()]
param(
    [string]$BackupFile = "",
    [string]$Database = "glocery_inventory_db",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$MysqlBinDir = "",
    [switch]$Force
)

$ErrorActionPreference = "Stop"

function Resolve-MysqlBin {
    $candidates = @(
        "C:\Program Files\MySQL\MySQL Server 8.0\bin",
        "C:\Program Files\MySQL\MySQL Server 8.4\bin",
        "C:\Program Files\MySQL\MySQL Server 9.0\bin",
        "C:\Program Files\MariaDB 10.4\bin",
        "C:\Program Files\MariaDB 10.5\bin",
        "C:\Program Files\MariaDB 10.6\bin",
        "C:\Program Files\MariaDB 11.4\bin",
        "C:\xampp\mysql\bin"
    )
    foreach ($dir in $candidates) {
        if (Test-Path (Join-Path $dir "mysql.exe")) { return $dir }
    }
    $cmd = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path -Parent $cmd.Source) }
    throw "mysql.exe was not found. Install MySQL Server or pass -MysqlBinDir."
}

$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $MysqlBinDir) { $MysqlBinDir = Resolve-MysqlBin }
if ($Database -notmatch '^[A-Za-z0-9_]+$') { throw "Invalid database name: $Database" }

$mysqlExe = Join-Path $MysqlBinDir "mysql.exe"
if (-not (Test-Path $mysqlExe)) { throw "mysql.exe not found at $mysqlExe" }

if (-not $BackupFile) {
    $backupDir = Join-Path $projectRoot "backups"
    $latest = Get-ChildItem -Path $backupDir -Filter "*.sql" -File -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $latest) { throw "No backup file found in $backupDir. Pass -BackupFile explicitly." }
    $BackupFile = $latest.FullName
}
$BackupFile = (Resolve-Path $BackupFile).Path

if (-not $Force) {
    Write-Host "WARNING: this imports '$BackupFile' into database '$Database'."
    Write-Host "Existing tables with the same names will be replaced."
    $answer = Read-Host "Type YES to continue"
    if ($answer -ne "YES") { throw "Restore cancelled." }
}

$authArgs = @("--user=$DbUser", "--host=localhost", "--port=3306", "--default-character-set=utf8mb4")
if ($DbPassword) { $authArgs += "--password=$DbPassword" }

Write-Host "Ensuring database '$Database' exists..."
& $mysqlExe @authArgs "-e" "CREATE DATABASE IF NOT EXISTS $Database CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
if ($LASTEXITCODE -ne 0) { throw "Could not create database '$Database' (exit code $LASTEXITCODE)." }

Write-Host "Restoring '$BackupFile' into '$Database'..."

$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $mysqlExe
$psi.Arguments = (($authArgs + @($Database)) -join " ")
$psi.UseShellExecute = $false
$psi.RedirectStandardInput = $true
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true

$process = [System.Diagnostics.Process]::Start($psi)
$fileStream = [System.IO.File]::OpenRead($BackupFile)
$buffer = New-Object byte[] 81920
while (($read = $fileStream.Read($buffer, 0, $buffer.Length)) -gt 0) {
    $process.StandardInput.BaseStream.Write($buffer, 0, $read)
}
$fileStream.Close()
$process.StandardInput.BaseStream.Flush()
$process.StandardInput.Close()

$stdout = $process.StandardOutput.ReadToEnd()
$stderr = $process.StandardError.ReadToEnd()
$process.WaitForExit()

if ($process.ExitCode -ne 0) {
    if ($stdout) { Write-Host $stdout }
    if ($stderr) { Write-Host $stderr }
    throw "Restore failed with exit code $($process.ExitCode)."
}

Write-Host "Restore completed. Row counts:"
& $mysqlExe @authArgs --batch -e "SELECT 'users' AS table_name, COUNT(*) AS row_count FROM users UNION ALL SELECT 'categories', COUNT(*) FROM categories UNION ALL SELECT 'suppliers', COUNT(*) FROM suppliers UNION ALL SELECT 'products', COUNT(*) FROM products UNION ALL SELECT 'stock_batches', COUNT(*) FROM stock_batches UNION ALL SELECT 'stock_movements', COUNT(*) FROM stock_movements UNION ALL SELECT 'sales', COUNT(*) FROM sales UNION ALL SELECT 'notifications', COUNT(*) FROM notifications UNION ALL SELECT 'system_settings', COUNT(*) FROM system_settings;" $Database
