@echo off
setlocal EnableExtensions
title Taicang Traffic - Startup
cd /d "%~dp0"

if /I "%~1"=="--check" goto :self_check

echo ================================================
echo   Taicang Traffic - Local Test Environment
echo ================================================
echo.

where java >nul 2>&1
if errorlevel 1 goto :java_missing
where node >nul 2>&1
if errorlevel 1 goto :node_missing
where npm.cmd >nul 2>&1
if errorlevel 1 goto :npm_missing
where mvn.cmd >nul 2>&1
if errorlevel 1 goto :maven_missing

echo [OK] Java, Maven, Node.js and npm are available

call :assert_port_free 8080 Backend
if errorlevel 1 goto :failed
call :assert_port_free 5173 WeChat-Frontend
if errorlevel 1 goto :failed
call :assert_port_free 80 Admin-Panel
if errorlevel 1 goto :failed

echo.
echo Step 1/5: Checking frontend dependencies...
pushd "%~dp0front-wechatfront"
if not exist "node_modules" (
    echo Installing WeChat frontend dependencies...
    call npm.cmd install --no-audit --no-fund
    if errorlevel 1 (
        popd
        echo [ERROR] npm install failed for WeChat frontend
        goto :failed
    )
) else (
    echo [OK] WeChat frontend dependencies are ready
)
popd

pushd "%~dp0front-wechatback"
if not exist "node_modules" (
    echo Installing admin panel dependencies...
    call npm.cmd install --no-audit --no-fund
    if errorlevel 1 (
        popd
        echo [ERROR] npm install failed for admin panel
        goto :failed
    )
) else (
    echo [OK] Admin panel dependencies are ready
)
popd

echo.
echo Step 2/5: Building backend...
pushd "%~dp0back-wechat\wechat"
call mvn.cmd clean package -DskipTests -q
if errorlevel 1 (
    popd
    echo [ERROR] Maven build failed. See the output above.
    goto :failed
)
if not exist "target\wechat-service-1.0.0.jar" (
    popd
    echo [ERROR] Backend JAR was not generated.
    goto :failed
)
popd
echo [OK] Backend built successfully

echo.
echo Step 3/5: Starting backend on port 8080...
start "Backend-8080" cmd /k "pushd ""%~dp0back-wechat\wechat"" && title Backend-8080 && java -jar ""target\wechat-service-1.0.0.jar"""
call :wait_for_port 8080 60
if errorlevel 1 (
    echo [ERROR] Backend did not become ready within 60 seconds.
    echo         Check the Backend-8080 window and the remote database network.
    goto :failed
)
echo [OK] Backend is listening on port 8080

echo.
echo Step 4/5: Starting WeChat frontend on port 5173...
start "WeChat-Front-5173" cmd /k "pushd ""%~dp0front-wechatfront"" && title WeChat-Front-5173 && npm.cmd run dev -- --host 0.0.0.0 --port 5173 --strictPort"
call :wait_for_port 5173 20
if errorlevel 1 (
    echo [ERROR] WeChat frontend did not start on port 5173.
    goto :failed
)
echo [OK] WeChat frontend is listening on port 5173

echo.
echo Step 5/5: Starting admin panel on port 80...
start "Admin-Panel-80" cmd /k "pushd ""%~dp0front-wechatback"" && title Admin-Panel-80 && npm.cmd run dev -- --host 0.0.0.0 --port 80 --strictPort"
call :wait_for_port 80 20
if errorlevel 1 (
    echo [ERROR] Admin panel did not start on port 80.
    echo         Check whether port 80 is reserved or blocked on this computer.
    goto :failed
)
echo [OK] Admin panel is listening on port 80

echo.
echo ================================================
echo   All services started successfully
echo.
echo   WeChat Frontend : http://localhost:5173
echo   Admin Panel     : http://localhost:80
echo   Backend API     : http://localhost:8080
echo.
echo   Run stop.bat to stop all three services.
echo ================================================
echo.
pause
exit /b 0

:assert_port_free
set "TASK_PORT=%~1"
set "TASK_SERVICE=%~2"
netstat -ano | findstr /R /C:":%TASK_PORT% .*LISTENING" >nul 2>&1
if not errorlevel 1 (
    echo [ERROR] Port %TASK_PORT% is already in use. Cannot start %TASK_SERVICE%.
    exit /b 1
)
exit /b 0

:wait_for_port
set "TASK_PORT=%~1"
set /a "TASK_REMAINING=%~2"
:wait_for_port_loop
netstat -ano | findstr /R /C:":%TASK_PORT% .*LISTENING" >nul 2>&1
if not errorlevel 1 exit /b 0
if %TASK_REMAINING% LEQ 0 exit /b 1
timeout /t 1 /nobreak >nul
set /a TASK_REMAINING-=1
goto :wait_for_port_loop

:java_missing
echo [ERROR] Java 17 or later was not found in PATH.
goto :failed

:maven_missing
echo [ERROR] Maven was not found in PATH.
goto :failed

:node_missing
echo [ERROR] Node.js was not found in PATH.
goto :failed

:npm_missing
echo [ERROR] npm was not found in PATH.
goto :failed

:self_check
where java >nul 2>&1 || (echo [ERROR] Java not found & exit /b 1)
where mvn.cmd >nul 2>&1 || (echo [ERROR] Maven not found & exit /b 1)
where node >nul 2>&1 || (echo [ERROR] Node.js not found & exit /b 1)
where npm.cmd >nul 2>&1 || (echo [ERROR] npm not found & exit /b 1)
if not exist "%~dp0back-wechat\wechat\pom.xml" (echo [ERROR] Backend project missing & exit /b 1)
if not exist "%~dp0front-wechatfront\package.json" (echo [ERROR] WeChat frontend project missing & exit /b 1)
if not exist "%~dp0front-wechatback\package.json" (echo [ERROR] Admin panel project missing & exit /b 1)
echo [OK] start.bat prerequisites and project paths are valid.
exit /b 0

:failed
echo.
echo Startup stopped. No additional services will be launched.
pause
exit /b 1
