@echo off
title Stop Taicang Services
cd /d "%~dp0"

echo.
echo  ================================================
echo    Stopping Taicang Traffic - All Services
echo  ================================================
echo.

:: Stop backend (Java on port 8080)
echo  [1/3] Stopping backend (8080)...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":8080" ^| findstr "LISTENING"') do (
    taskkill /f /pid %%a >nul 2>&1
    echo        Stopped process on port 8080 (PID: %%a)
)
for /f "tokens=1" %%a in ('jps -l 2^>nul ^| findstr "WechatApplication"') do (
    taskkill /f /pid %%a >nul 2>&1
    echo        Stopped WechatApplication (PID: %%a)
)

:: Stop frontend (port 5173)
echo  [2/3] Stopping WeChat frontend (5173)...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":5173" ^| findstr "LISTENING"') do (
    taskkill /f /pid %%a >nul 2>&1
    echo        Stopped process on port 5173 (PID: %%a)
)

:: Stop admin (port 80)
echo  [3/3] Stopping admin panel (80)...
for /f "tokens=5" %%a in ('netstat -ano ^| findstr ":80" ^| findstr "LISTENING"') do (
    taskkill /f /pid %%a >nul 2>&1
    echo        Stopped process on port 80 (PID: %%a)
)

echo.
echo  ================================================
echo    All services stopped
echo  ================================================
echo.
pause
