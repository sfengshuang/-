# 一键配置Java和Maven环境变量

Write-Host "=== 一键配置Java和Maven环境变量 ===" -ForegroundColor Cyan

# ==================== 配置JAVA_HOME ====================
Write-Host "`n【1/4】配置JAVA_HOME..." -ForegroundColor Yellow

# 查找Java安装路径
$javaPaths = @(
    "C:\Program Files\Eclipse Adoptium",
    "C:\Program Files\Java",
    "C:\Program Files (x86)\Java"
)

$javaHome = $null
foreach ($basePath in $javaPaths) {
    if (Test-Path $basePath) {
        $jdkDirs = Get-ChildItem $basePath -Directory | Where-Object { $_.Name -like '*jdk*' }
        if ($jdkDirs) {
            $javaHome = $jdkDirs[0].FullName
            break
        }
    }
}

if ($javaHome) {
    Write-Host "找到Java: $javaHome" -ForegroundColor Green
    
    # 设置JAVA_HOME
    [Environment]::SetEnvironmentVariable("JAVA_HOME", $javaHome, "User")
    $env:JAVA_HOME = $javaHome
    Write-Host "✓ JAVA_HOME已设置" -ForegroundColor Green
} else {
    Write-Host "✗ 未找到Java安装路径" -ForegroundColor Red
    Write-Host "请手动安装JDK 21并设置JAVA_HOME" -ForegroundColor Yellow
    exit 1
}

# ==================== 配置MAVEN_HOME ====================
Write-Host "`n【2/4】配置MAVEN_HOME..." -ForegroundColor Yellow

$mavenPaths = @(
    "C:\apache-maven",
    "C:\Program Files\Apache\maven",
    "$env:USERPROFILE\.maven"
)

$mavenHome = $null
foreach ($basePath in $mavenPaths) {
    if (Test-Path $basePath) {
        $mavenDirs = Get-ChildItem $basePath -Directory -ErrorAction SilentlyContinue | Where-Object { $_.Name -like '*maven*' }
        if ($mavenDirs) {
            $mavenHome = $mavenDirs[0].FullName
            break
        }
    }
}

if ($mavenHome) {
    Write-Host "找到Maven: $mavenHome" -ForegroundColor Green
    
    # 设置MAVEN_HOME
    [Environment]::SetEnvironmentVariable("MAVEN_HOME", $mavenHome, "User")
    $env:MAVEN_HOME = $mavenHome
    Write-Host "✓ MAVEN_HOME已设置" -ForegroundColor Green
} else {
    Write-Host "✗ 未找到Maven安装路径" -ForegroundColor Red
    Write-Host "请运行 install-maven.ps1 脚本安装Maven" -ForegroundColor Yellow
    Write-Host "或手动下载: https://maven.apache.org/download.cgi" -ForegroundColor Yellow
}

# ==================== 更新PATH ====================
Write-Host "`n【3/4】更新PATH环境变量..." -ForegroundColor Yellow

$currentPath = [Environment]::GetEnvironmentVariable("Path", "User")
$pathsToAdd = @()

if ($javaHome -and $currentPath -notlike "*$javaHome\bin*") {
    $pathsToAdd += "$javaHome\bin"
}

if ($mavenHome -and $currentPath -notlike "*$mavenHome\bin*") {
    $pathsToAdd += "$mavenHome\bin"
}

if ($pathsToAdd.Count -gt 0) {
    $newPath = $currentPath
    foreach ($path in $pathsToAdd) {
        $newPath += ";$path"
    }
    
    [Environment]::SetEnvironmentVariable("Path", $newPath, "User")
    
    # 更新当前会话
    $env:Path = $env:Path + ";" + ($pathsToAdd -join ";")
    
    Write-Host "✓ PATH已更新，添加:" -ForegroundColor Green
    foreach ($path in $pathsToAdd) {
        Write-Host "  - $path" -ForegroundColor Gray
    }
} else {
    Write-Host "✓ PATH已包含Java和Maven" -ForegroundColor Green
}

# ==================== 验证配置 ====================
Write-Host "`n【4/4】验证配置..." -ForegroundColor Yellow

Write-Host "`nJava版本:" -ForegroundColor Cyan
try {
    java -version 2>&1 | Select-Object -First 1
    Write-Host "✓ Java配置正确" -ForegroundColor Green
} catch {
    Write-Host "✗ Java配置有误" -ForegroundColor Red
}

if ($mavenHome) {
    Write-Host "`nMaven版本:" -ForegroundColor Cyan
    try {
        mvn -version 2>&1 | Select-Object -First 3
        Write-Host "✓ Maven配置正确" -ForegroundColor Green
    } catch {
        Write-Host "✗ Maven配置有误" -ForegroundColor Red
    }
}

# ==================== 总结 ====================
Write-Host "`n=== 配置完成 ===" -ForegroundColor Cyan
Write-Host "`n环境变量已设置:" -ForegroundColor Green
Write-Host "  JAVA_HOME = $([Environment]::GetEnvironmentVariable('JAVA_HOME', 'User'))" -ForegroundColor Gray
if ($mavenHome) {
    Write-Host "  MAVEN_HOME = $([Environment]::GetEnvironmentVariable('MAVEN_HOME', 'User'))" -ForegroundColor Gray
}

Write-Host "`n下一步:" -ForegroundColor Yellow
if ($mavenHome) {
    Write-Host "  1. 重启PowerShell（重要！）" -ForegroundColor White
    Write-Host "  2. 运行: mvn -version" -ForegroundColor White
    Write-Host "  3. 编译项目: cd research-system-api; mvn clean package" -ForegroundColor White
} else {
    Write-Host "  1. 安装Maven: .\install-maven.ps1" -ForegroundColor White
    Write-Host "  2. 重启PowerShell" -ForegroundColor White
    Write-Host "  3. 运行: mvn -version" -ForegroundColor White
}

Write-Host "`n提示: 环境变量在当前PowerShell会话中已生效，但其他程序需要重启才能使用。" -ForegroundColor Cyan
