Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  用户编辑功能完整测试" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# 1. 登录获取token
Write-Host "[1/4] 登录系统..." -ForegroundColor Yellow
try {
    $loginResponse = Invoke-WebRequest -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}' -UseBasicParsing
    $token = ($loginResponse.Content | ConvertFrom-Json).data.token
    Write-Host "✓ 登录成功`n" -ForegroundColor Green
} catch {
    Write-Host "✗ 登录失败: $_" -ForegroundColor Red
    exit 1
}

$headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}

# 2. 获取用户列表
Write-Host "[2/4] 获取用户列表..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
    $users = ($response.Content | ConvertFrom-Json).data.records
    $testUser = $users | Where-Object { $_.username -ne "admin" } | Select-Object -First 1
    
    if ($testUser) {
        Write-Host "✓ 找到测试用户: $($testUser.username) (ID: $($testUser.id))" -ForegroundColor Green
        Write-Host "  当前姓名: $($testUser.realName)`n" -ForegroundColor Gray
    } else {
        Write-Host "✗ 没有找到可测试的用户" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "✗ 获取用户列表失败: $_" -ForegroundColor Red
    exit 1
}

# 3. 更新用户信息
Write-Host "[3/4] 更新用户信息..." -ForegroundColor Yellow
$newName = "测试用户_$(Get-Date -Format 'HHmmss')"
$body = @{
    id = $testUser.id
    realName = $newName
    email = "updated_$($testUser.id)@test.com"
    phone = "13900000000"
} | ConvertTo-Json

try {
    $updateResponse = Invoke-WebRequest -Uri "http://localhost:8080/system/user" -Method PUT -Headers $headers -Body $body -UseBasicParsing
    $result = $updateResponse.Content | ConvertFrom-Json
    
    if ($result.code -eq 0) {
        Write-Host "✓ 更新成功`n" -ForegroundColor Green
    } else {
        Write-Host "✗ 更新失败: $($result.message)`n" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "✗ 请求失败: $_" -ForegroundColor Red
    if ($_.ErrorDetails.Message) {
        Write-Host "响应: $($_.ErrorDetails.Message)" -ForegroundColor Red
    }
    exit 1
}

# 4. 验证更新
Write-Host "[4/4] 验证更新结果..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://localhost:8080/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
    $users = ($response.Content | ConvertFrom-Json).data.records
    $updatedUser = $users | Where-Object { $_.id -eq $testUser.id } | Select-Object -First 1
    
    if ($updatedUser.realName -eq $newName) {
        Write-Host "✓ 验证成功！" -ForegroundColor Green
        Write-Host "  更新后姓名: $($updatedUser.realName)" -ForegroundColor Green
        Write-Host "  更新后邮箱: $($updatedUser.email)" -ForegroundColor Green
        Write-Host "  更新后电话: $($updatedUser.phone)`n" -ForegroundColor Green
    } else {
        Write-Host "✗ 验证失败：姓名不匹配" -ForegroundColor Red
        Write-Host "  期望: $newName" -ForegroundColor Red
        Write-Host "  实际: $($updatedUser.realName)`n" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 验证失败: $_`n" -ForegroundColor Red
}

# 测试总结
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  测试完成！" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan
