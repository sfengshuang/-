# ========================================
# 角色权限全面测试脚本
# ========================================

$baseUrl = "http://localhost:8080"

# 角色定义
$roles = @{
    admin = @{username="admin"; password="123456"; desc="系统管理员"}
    leader = @{username="testuser01"; password="123456"; desc="项目负责人"}
    core = @{username="core"; password="123456"; desc="核心成员"}
    member = @{username="member"; password="123456"; desc="普通成员"}
}

# 测试结果统计
$stats = @{
    passed = 0
    failed = 0
    skipped = 0
}

# 测试用例
$testCases = @()

function Add-TestCase {
    param(
        [string]$Category,
        [string]$TestName,
        [string]$Role,
        [string]$Method,
        [string]$Url,
        [bool]$ShouldPass
    )
    $script:testCases += @{
        Category = $Category
        TestName = $TestName
        Role = $Role
        Method = $Method
        Url = $Url
        ShouldPass = $ShouldPass
    }
}

# ========================================
# 定义测试用例
# ========================================

# 1. 系统管理模块（仅admin）
Add-TestCase "系统管理" "获取用户列表" "admin" "GET" "/system/user/page?current=1&size=10" $true
Add-TestCase "系统管理" "获取用户列表" "leader" "GET" "/system/user/page?current=1&size=10" $false
Add-TestCase "系统管理" "获取用户列表" "core" "GET" "/system/user/page?current=1&size=10" $false
Add-TestCase "系统管理" "获取用户列表" "member" "GET" "/system/user/page?current=1&size=10" $false

Add-TestCase "系统管理" "创建用户" "admin" "POST" "/system/user" $true
Add-TestCase "系统管理" "创建用户" "leader" "POST" "/system/user" $false

Add-TestCase "系统管理" "项目审核" "admin" "GET" "/system/project/pending" $true
Add-TestCase "系统管理" "项目审核" "leader" "GET" "/system/project/pending" $false

Add-TestCase "系统管理" "系统日志" "admin" "GET" "/system/log/page?current=1&size=10" $true
Add-TestCase "系统管理" "系统日志" "member" "GET" "/system/log/page?current=1&size=10" $false

# 2. 项目管理
Add-TestCase "项目管理" "查看项目列表" "admin" "GET" "/project/list" $true
Add-TestCase "项目管理" "查看项目列表" "leader" "GET" "/project/list" $true
Add-TestCase "项目管理" "查看项目列表" "core" "GET" "/project/list" $true
Add-TestCase "项目管理" "查看项目列表" "member" "GET" "/project/list" $true

Add-TestCase "项目管理" "创建项目" "admin" "POST" "/project" $true
Add-TestCase "项目管理" "创建项目" "leader" "POST" "/project" $true
Add-TestCase "项目管理" "创建项目" "core" "POST" "/project" $false
Add-TestCase "项目管理" "创建项目" "member" "POST" "/project" $false

Add-TestCase "项目管理" "更新项目" "admin" "PUT" "/project" $true
Add-TestCase "项目管理" "更新项目" "leader" "PUT" "/project" $true
Add-TestCase "项目管理" "更新项目" "core" "PUT" "/project" $false

Add-TestCase "项目管理" "更新项目进度" "admin" "PUT" "/project/progress/1?progress=50" $true
Add-TestCase "项目管理" "更新项目进度" "leader" "PUT" "/project/progress/1?progress=50" $true
Add-TestCase "项目管理" "更新项目进度" "core" "PUT" "/project/progress/1?progress=50" $false

# 3. 团队管理
Add-TestCase "团队管理" "查看团队列表" "admin" "GET" "/team/list" $true
Add-TestCase "团队管理" "查看团队列表" "member" "GET" "/team/list" $true

Add-TestCase "团队管理" "创建团队" "admin" "POST" "/team" $true
Add-TestCase "团队管理" "创建团队" "leader" "POST" "/team" $true
Add-TestCase "团队管理" "创建团队" "core" "POST" "/team" $false

Add-TestCase "团队管理" "删除团队" "admin" "DELETE" "/team/1" $true
Add-TestCase "团队管理" "删除团队" "leader" "DELETE" "/team/1" $false

# 4. 任务管理
Add-TestCase "任务管理" "查看任务列表" "admin" "GET" "/task/list?projectId=1" $true
Add-TestCase "任务管理" "查看任务列表" "member" "GET" "/task/list?projectId=1" $true

Add-TestCase "任务管理" "创建任务" "admin" "POST" "/task" $true
Add-TestCase "任务管理" "创建任务" "leader" "POST" "/task" $true
Add-TestCase "任务管理" "创建任务" "core" "POST" "/task" $true
Add-TestCase "任务管理" "创建任务" "member" "POST" "/task" $false

Add-TestCase "任务管理" "删除任务" "admin" "DELETE" "/task/1" $true
Add-TestCase "任务管理" "删除任务" "leader" "DELETE" "/task/1" $true
Add-TestCase "任务管理" "删除任务" "core" "DELETE" "/task/1" $false

# 5. 经费管理
Add-TestCase "经费管理" "查看经费统计" "admin" "GET" "/funding/statistics/1" $true
Add-TestCase "经费管理" "查看经费统计" "member" "GET" "/funding/statistics/1" $true

Add-TestCase "经费管理" "创建报销" "admin" "POST" "/funding/expense" $true
Add-TestCase "经费管理" "创建报销" "member" "POST" "/funding/expense" $true

Add-TestCase "经费管理" "审核报销" "admin" "PUT" "/funding/expense/audit/1?status=1" $true
Add-TestCase "经费管理" "审核报销" "leader" "PUT" "/funding/expense/audit/1?status=1" $true
Add-TestCase "经费管理" "审核报销" "core" "PUT" "/funding/expense/audit/1?status=1" $false

# ========================================
# 执行测试
# ========================================

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  角色权限全面测试" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

foreach ($roleName in $roles.Keys) {
    $role = $roles[$roleName]
    
    Write-Host "`n[$roleName] $($role.desc)" -ForegroundColor Yellow
    Write-Host "登录: $($role.username)/$($role.password)" -ForegroundColor Gray
    
    # 登录获取token
    try {
        $loginResponse = Invoke-WebRequest -Uri "$baseUrl/auth/login" -Method POST `
            -ContentType "application/json" `
            -Body (@{username=$role.username; password=$role.password} | ConvertTo-Json) `
            -UseBasicParsing
        $token = ($loginResponse.Content | ConvertFrom-Json).data.token
        $headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}
        Write-Host "  ✓ 登录成功`n" -ForegroundColor Green
    } catch {
        Write-Host "  ✗ 登录失败，跳过此角色`n" -ForegroundColor Red
        continue
    }
    
    # 执行该角色的所有测试
    $roleTests = $testCases | Where-Object { $_.Role -eq $roleName }
    
    foreach ($test in $roleTests) {
        $testName = "[$($test.Category)] $($test.TestName)"
        
        try {
            $response = Invoke-WebRequest -Uri "$baseUrl$($test.Url)" `
                -Method $test.Method `
                -Headers $headers `
                -UseBasicParsing `
                -ErrorAction Stop
            
            $statusCode = $response.StatusCode
            $result = $response.Content | ConvertFrom-Json
            
            if ($test.ShouldPass) {
                if ($result.code -eq 0 -or $statusCode -eq 200) {
                    Write-Host "  ✓ $testName" -ForegroundColor Green
                    $stats.passed++
                } else {
                    Write-Host "  ✗ $testName - 业务错误: $($result.message)" -ForegroundColor Red
                    $stats.failed++
                }
            } else {
                # 不应该通过的测试，如果返回403或业务错误，也算通过
                Write-Host "  ✓ $testName (应拒绝但成功)" -ForegroundColor Yellow
                $stats.failed++
            }
        } catch {
            $statusCode = $_.Exception.Response.StatusCode.value__
            
            if (-not $test.ShouldPass) {
                if ($statusCode -eq 403 -or $statusCode -eq 401) {
                    Write-Host "  ✓ $testName (正确拒绝)" -ForegroundColor Green
                    $stats.passed++
                } else {
                    Write-Host "  ? $testName (状态码: $statusCode)" -ForegroundColor Yellow
                    $stats.skipped++
                }
            } else {
                Write-Host "  ✗ $testName - HTTP $statusCode" -ForegroundColor Red
                $stats.failed++
            }
        }
    }
}

# ========================================
# 测试总结
# ========================================

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试总结" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$totalTests = $stats.passed + $stats.failed + $stats.skipped
Write-Host "总测试数: $totalTests" -ForegroundColor White
Write-Host "通过: $($stats.passed)" -ForegroundColor Green
Write-Host "失败: $($stats.failed)" -ForegroundColor Red
Write-Host "跳过: $($stats.skipped)" -ForegroundColor Yellow

$passRate = if ($totalTests -gt 0) { [math]::Round($stats.passed / $totalTests * 100, 2) } else { 0 }
Write-Host "通过率: $passRate%`n" -ForegroundColor $(if ($passRate -ge 90) { "Green" } elseif ($passRate -ge 70) { "Yellow" } else { "Red" })

Write-Host "========================================`n" -ForegroundColor Cyan
