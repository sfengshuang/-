# Maven自动下载和安装脚本

Write-Host "=== Maven自动安装脚本 ===" -ForegroundColor Cyan

# 检查是否已安装
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    Write-Host "✓ Maven已安装" -ForegroundColor Green
    mvn -version
    exit
}

Write-Host "`n1. 下载Maven..." -ForegroundColor Yellow

$downloadUrl = "https://dlcdn.apache.org/maven/maven-3/3.9.6/binaries/apache-maven-3.9.6-bin.zip"
$installDir = "C:\apache-maven"
$zipFile = "$env:TEMP\apache-maven.zip"

try {
    # 下载Maven
    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipFile -UseBasicParsing
    Write-Host "✓ 下载完成" -ForegroundColor Green
    
    Write-Host "`n2. 解压到 $installDir ..." -ForegroundColor Yellow
    
    # 创建安装目录
    if (!(Test-Path $installDir)) {
        New-Item -ItemType Directory -Force -Path $installDir | Out-Null
    }
    
    # 解压
    Expand-Archive -Path $zipFile -DestinationPath $installDir -Force
    Write-Host "✓ 解压完成" -ForegroundColor Green
    
    # 获取Maven目录
    $mavenHome = Get-ChildItem "$installDir\apache-maven-*" | Select-Object -First 1
    $mavenPath = $mavenHome.FullName
    
    Write-Host "`n3. Maven路径: $mavenPath" -ForegroundColor Green
    
    Write-Host "`n4. 配置环境变量..." -ForegroundColor Yellow
    
    # 设置用户环境变量
    [Environment]::SetEnvironmentVariable("MAVEN_HOME", $mavenPath, "User")
    
    # 更新PATH
    $currentPath = [Environment]::GetEnvironmentVariable("Path", "User")
    if ($currentPath -notlike "*$mavenPath\bin*") {
        $newPath = "$currentPath;$mavenPath\bin"
        [Environment]::SetEnvironmentVariable("Path", $newPath, "User")
        Write-Host "✓ 环境变量配置完成" -ForegroundColor Green
    } else {
        Write-Host "✓ PATH中已包含Maven" -ForegroundColor Green
    }
    
    Write-Host "`n5. 验证安装..." -ForegroundColor Yellow
    
    # 刷新当前会话的环境变量
    $env:MAVEN_HOME = $mavenPath
    $env:Path = "$env:Path;$mavenPath\bin"
    
    # 验证
    mvn -version
    
    Write-Host "`n=== 安装完成 ===" -ForegroundColor Cyan
    Write-Host "请重启PowerShell或命令行使环境变量生效" -ForegroundColor Yellow
    Write-Host "然后运行: mvn -version" -ForegroundColor Yellow
    
} catch {
    Write-Host "✗ 安装失败: $_" -ForegroundColor Red
    Write-Host "`n请手动下载并安装Maven" -ForegroundColor Yellow
    Write-Host "下载地址: https://maven.apache.org/download.cgi" -ForegroundColor Yellow
}

# 清理临时文件
if (Test-Path $zipFile) {
    Remove-Item $zipFile -ErrorAction SilentlyContinue
}
