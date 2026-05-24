@echo off
echo ========================================
echo  高校科研项目管理系统 - 后端启动
echo ========================================
echo.

cd /d "%~dp0research-system-api"

echo [INFO] 正在检查 Maven 配置...
call mvn --version
if errorlevel 1 (
    echo [ERROR] 未检测到 Maven，请确保已安装 Maven
    pause
    exit /b 1
)

echo.
echo [INFO] 正在启动 Spring Boot 应用...
echo [INFO] 访问地址: http://localhost:8080
echo [INFO] API文档: http://localhost:8080/swagger-ui.html
echo.

call mvn spring-boot:run

pause
