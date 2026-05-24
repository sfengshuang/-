Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  系统管理模块功能测试" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"

# 1. 登录获取token
Write-Host "`n[1/6] 登录获取Token..." -ForegroundColor Yellow
try {
    $loginBody = '{"username":"admin","password":"123456"}'
    $loginResponse = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body $loginBody
    if ($loginResponse.code -ne 0) {
        Write-Host "登录失败: $($loginResponse.message)" -ForegroundColor Red
        exit 1
    }
    $token = $loginResponse.data.token
    Write-Host "✓ 登录成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 登录失败: $_" -ForegroundColor Red
    exit 1
}

$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}

# 2. 测试获取用户列表
Write-Host "`n[2/6] 获取用户列表..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$baseUrl/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
    $data = ($response.Content | ConvertFrom-Json).data
    Write-Host "✓ 获取成功，用户数量: $($data.records.Count)" -ForegroundColor Green
    $firstUser = $data.records[0]
    Write-Host "  第一个用户: $($firstUser.username) - $($firstUser.realName)" -ForegroundColor Gray
} catch {
    Write-Host "✗ 获取用户列表失败: $_" -ForegroundColor Red
}

# 3. 测试添加用户
Write-Host "`n[3/6] 添加用户..." -ForegroundColor Yellow
try {
    $newUser = @{
        username = "test_$(Get-Date -Format 'yyyyMMddHHmmss')"
        realName = "测试用户"
        studentId = "T$(Get-Random -Maximum 9999)"
        role = "member"
        department = "计算机学院"
        email = "test$(Get-Random -Maximum 9999)@test.com"
        phone = "138$(Get-Random -Minimum 10000000 -Maximum 99999999)"
        status = 1
    } | ConvertTo-Json -Depth 3
    
    $response = Invoke-WebRequest -Uri "$baseUrl/system/user" -Method POST -Headers $headers -Body $newUser -UseBasicParsing
    $data = $response.Content | ConvertFrom-Json
    if ($data.code -eq 0) {
        Write-Host "✓ 添加用户成功" -ForegroundColor Green
    } else {
        Write-Host "✗ 添加用户失败: $($data.message)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 添加用户失败: $_" -ForegroundColor Red
}

# 4. 测试更新用户
Write-Host "`n[4/6] 更新用户信息..." -ForegroundColor Yellow
try {
    # 先获取用户列表
    $response = Invoke-WebRequest -Uri "$baseUrl/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
    $users = ($response.Content | ConvertFrom-Json).data.records
    
    # 找到一个非admin用户
    $testUser = $users | Where-Object { $_.username -ne "admin" } | Select-Object -First 1
    
    if ($testUser) {
        $updateData = @{
            id = $testUser.id
            realName = "更新后的姓名"
            email = "updated@test.com"
            phone = "13900000000"
        } | ConvertTo-Json
        
        $response = Invoke-WebRequest -Uri "$baseUrl/system/user" -Method PUT -Headers $headers -Body $updateData -UseBasicParsing
        $data = $response.Content | ConvertFrom-Json
        
        if ($data.code -eq 0) {
            Write-Host "✓ 更新用户成功" -ForegroundColor Green
        } else {
            Write-Host "✗ 更新用户失败: $($data.message)" -ForegroundColor Red
        }
    } else {
        Write-Host "⚠ 没有找到可更新的用户（除admin外）" -ForegroundColor Yellow
    }
} catch {
    Write-Host "✗ 更新用户失败: $_" -ForegroundColor Red
    Write-Host "  错误详情: $($_.Exception.Message)" -ForegroundColor Gray
}

# 5. 测试更新用户状态
Write-Host "`n[5/6] 更新用户状态（禁用/启用）..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$baseUrl/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
    $users = ($response.Content | ConvertFrom-Json).data.records
    $testUser = $users | Where-Object { $_.username -ne "admin" } | Select-Object -First 1
    
    if ($testUser) {
        # 禁用用户
        $newStatus = if ($testUser.status -eq 1) { 0 } else { 1 }
        $action = if ($newStatus -eq 0) { "禁用" } else { "启用" }
        
        $response = Invoke-WebRequest -Uri "$baseUrl/system/user/status/$($testUser.id)?status=$newStatus" -Method PUT -Headers $headers -UseBasicParsing
        $data = $response.Content | ConvertFrom-Json
        
        if ($data.code -eq 0) {
            Write-Host "✓ $($action)用户成功" -ForegroundColor Green
        } else {
            Write-Host "✗ $($action)用户失败: $($data.message)" -ForegroundColor Red
        }
    } else {
        Write-Host "⚠ 没有找到可操作的用户" -ForegroundColor Yellow
    }
} catch {
    Write-Host "✗ 更新用户状态失败: $_" -ForegroundColor Red
}

# 6. 测试获取待审核项目
Write-Host "`n[6/6] 获取待审核项目..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$baseUrl/system/project/pending" -Headers $headers -UseBasicParsing
    $data = $response.Content | ConvertFrom-Json
    
    if ($data.code -eq 0) {
        $projectCount = $data.data.Count
        if ($projectCount -gt 0) {
            Write-Host "✓ 获取成功，待审核项目数: $projectCount" -ForegroundColor Green
            foreach ($project in $data.data) {
                Write-Host "  - $($project.name) (负责人: $($project.leader))" -ForegroundColor Gray
            }
        } else {
            Write-Host "✓ 获取成功，当前无待审核项目" -ForegroundColor Green
        }
    } else {
        Write-Host "✗ 获取失败: $($data.message)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 获取待审核项目失败: $_" -ForegroundColor Red
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试完成" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
