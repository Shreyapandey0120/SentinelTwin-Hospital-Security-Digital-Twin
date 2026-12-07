@echo off
set "PG_BIN=%USERPROFILE%\pgsql17\pgsql\bin"
set "PG_DATA=%USERPROFILE%\pgsql17\data"
set "PG_LOG=%USERPROFILE%\pgsql17\postgres.log"

if not exist "%PG_DATA%\PG_VERSION" (
    "%PG_BIN%\initdb.exe" -D "%PG_DATA%" -U postgres --auth=trust --encoding=UTF8 --locale=C
)

"%PG_BIN%\pg_ctl.exe" -D "%PG_DATA%" status >nul 2>&1
if errorlevel 1 (
    "%PG_BIN%\pg_ctl.exe" -D "%PG_DATA%" -l "%PG_LOG%" -o "-p 5432" start
) else (
    "%PG_BIN%\pg_ctl.exe" -D "%PG_DATA%" status
)
