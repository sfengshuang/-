@echo off
echo ========================================
echo  高校科研项目管理系统 - 前端启动
echo ========================================
echo.

cd /d "%~dp0research-system-ui"

if not exist "node_modules" (
    echo [INFO] 正在安装依赖...
    call npm install
    if errorlevel 1 (
        echo [ERROR] 依赖安装失败！
        pause
        exit /b 1
    )
)

echo [INFO] 正在启动开发服务器...
echo [INFO] 访问地址: http://localhost:5173
echo.

npm run dev

pause
