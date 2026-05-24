#!/usr/bin/env python3
"""重启后端服务"""
import subprocess
import time
import os
import signal

print("=" * 60)
print("🔄 重启后端服务")
print("=" * 60)

# 停止现有进程
print("\n🛑 停止现有Java进程...")
subprocess.run("taskkill /F /IM java.exe", shell=True, capture_output=True)
time.sleep(3)

# 启动后端
print("\n🚀 启动后端服务...")
backend_dir = r"c:\Users\17862\Desktop\毕业设计\system\research-system-api"

# 使用PowerShell启动新窗口
startup_cmd = f'powershell -Command "cd \'{backend_dir}\'; & \'..\\mvnw.cmd\' spring-boot:run"'

# 使用start命令在新窗口启动
os.system(f'start "后端服务" {startup_cmd}')

print("✅ 后端服务正在启动...")
print("\n等待10秒让服务完全启动...")
for i in range(10, 0, -1):
    print(f"  {i}...", end=" ", flush=True)
    time.sleep(1)

print("\n✅ 后端服务启动完成！")
