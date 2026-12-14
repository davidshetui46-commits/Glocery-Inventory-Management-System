[CmdletBinding()]
param(
    [string]$Database = "glocery_inventory_db",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$MysqlBinDir = "",
    [string]$OutputDir = ""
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
        if (Test-Path (Join-Path $dir "mysqldump.exe")) { return $dir }
    }
    $cmd = Get-Command mysqldump.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path -Parent $cmd.Source) }
    throw "mysqldump.exe was not found. Install MySQL Server or pass -MysqlBinDir."
}

$projectRoot = Split-Path -Parent $PSScriptRoot
if (-not $MysqlBinDir) { $MysqlBinDir = Resolve-MysqlBin }
if (-not $OutputDir) { $OutputDir = Join-Path $projectRoot "backups" }

$dumpExe = Join-Path $MysqlBinDir "mysqldump.exe"
if (-not (Test-Path $dumpExe)) { throw "mysqldump.exe not found at $dumpExe" }

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$stamp = Get-Date -Format "yyyyMMdd_HHmmss"
$backupFile = Join-Path $OutputDir "$($Database)_$stamp.sql"

$arguments = @(
    "--user=$DbUser",
    "--host=localhost",
    "--port=3306",
    "--single-transaction",
    "--column-statistics=0",
    "--routines",
    "--triggers",
    "--default-character-set=utf8mb4",
    "--result-file=$backupFile"
)
if ($DbPassword) { $arguments += "--password=$DbPassword" }
$arguments += $Database

Write-Host "Backing up database '$Database' to:"
Write-Host "  $backupFile"

& $dumpExe @arguments
if ($LASTEXITCODE -ne 0) {
    throw "mysqldump failed with exit code $LASTEXITCODE"
}

$size = (Get-Item $backupFile).Length
if ($size -le 0) { throw "Backup file is empty: $backupFile" }

Write-Host ("Backup completed successfully ({0:N0} bytes)." -f $size)
