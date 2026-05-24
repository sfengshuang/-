@echo off
chcp 65001
echo ============================================================
echo 启动后端服务
echo ============================================================
cd /d "%~dp0research-system-api"
echo 正在启动后端服务，请稍候...
call "..\mvnw.cmd" spring-boot:run