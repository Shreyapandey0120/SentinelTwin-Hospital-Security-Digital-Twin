$pgRoot = Join-Path $env:USERPROFILE "pgsql17\pgsql"
$pgBin = Join-Path $pgRoot "bin"
$pgData = Join-Path $env:USERPROFILE "pgsql17\data"
$pgLog = Join-Path $env:USERPROFILE "pgsql17\postgres.log"

if (-not (Test-Path (Join-Path $pgBin "postgres.exe"))) {
    Write-Error "PostgreSQL binaries not found at $pgBin"
    exit 1
}

if (-not (Test-Path (Join-Path $pgData "PG_VERSION"))) {
    & (Join-Path $pgBin "initdb.exe") -D $pgData -U postgres --auth=trust --encoding=UTF8 --locale=C
}

$status = & (Join-Path $pgBin "pg_ctl.exe") -D $pgData status 2>&1
if ($LASTEXITCODE -ne 0) {
    & (Join-Path $pgBin "pg_ctl.exe") -D $pgData -l $pgLog -o "-p 5432" start
} else {
    Write-Output $status
}
