# 测试文档权限添加功能
$BASE_URL = "http://localhost:8080"

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  文档权限添加功能测试" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# 1. 管理员登录
Write-Host "[1/5] 管理员登录..." -ForegroundColor Yellow
$adminLogin = @{
    username = "admin"
    password = "123456"
} | ConvertTo-Json

try {
    $adminResponse = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body $adminLogin
    $adminToken = $adminResponse.data.token
    Write-Host "✓ 管理员登录成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 登录失败: $($_.Exception.Message)" -ForegroundColor Red
    exit
}

$adminHeaders = @{
    "Authorization" = "Bearer $adminToken"
    "Content-Type" = "application/json"
}

# 2. 获取文档列表
Write-Host "`n[2/5] 获取文档列表..." -ForegroundColor Yellow
try {
    $documents = Invoke-RestMethod -Uri "$BASE_URL/document/list" -Headers $adminHeaders
    Write-Host "✓ 获取文档列表成功" -ForegroundColor Green
    Write-Host "  文档数量: $($documents.data.Count)" -ForegroundColor Gray
} catch {
    Write-Host "✗ 获取文档列表失败: $($_.Exception.Message)" -ForegroundColor Red
    exit
}

if ($documents.data.Count -eq 0) {
    Write-Host "✗ 没有文档，无法测试" -ForegroundColor Red
    exit
}

# 选择第一个文档
$testDoc = $documents.data[0]
$docId = $testDoc.id
Write-Host "  测试文档ID: $docId" -ForegroundColor Gray
Write-Host "  文档标题: $($testDoc.title)" -ForegroundColor Gray

# 3. 获取团队成员列表
Write-Host "`n[3/5] 获取团队成员列表..." -ForegroundColor Yellow
$teamId = $testDoc.teamId

if ($teamId) {
    Write-Host "  团队ID: $teamId" -ForegroundColor Gray
    try {
        $members = Invoke-RestMethod -Uri "$BASE_URL/team-member/list/$teamId" -Headers $adminHeaders
        Write-Host "✓ 获取团队成员成功" -ForegroundColor Green
        Write-Host "  成员数量: $($members.data.Count)" -ForegroundColor Gray
        
        if ($members.data.Count -gt 0) {
            $testMember = $members.data[0]
            $userId = $testMember.userId
            $userName = $testMember.realName
            Write-Host "  测试用户: $userName (ID: $userId)" -ForegroundColor Gray
        } else {
            Write-Host "⚠ 团队没有成员，使用用户ID=15" -ForegroundColor Yellow
            $userId = 15
            $userName = "测试用户"
        }
    } catch {
        Write-Host "⚠ 获取团队成员失败，使用用户ID=15" -ForegroundColor Yellow
        $userId = 15
        $userName = "测试用户"
    }
} else {
    Write-Host "⚠ 文档没有团队ID，使用用户ID=15" -ForegroundColor Yellow
    $userId = 15
    $userName = "测试用户"
}

# 4. 设置文档权限
Write-Host "`n[4/5] 设置文档权限..." -ForegroundColor Yellow
$setPermission = @{
    documentId = $docId
    userId = $userId
    permissionType = "edit"
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri "$BASE_URL/document/permission" -Method POST -Headers $adminHeaders -Body $setPermission
    Write-Host "✓ 权限设置成功" -ForegroundColor Green
    Write-Host "  响应: $($response.message)" -ForegroundColor Gray
} catch {
    Write-Host "✗ 权限设置失败: $($_.Exception.Message)" -ForegroundColor Red
    $errorDetail = $_.Exception.Response
    if ($errorDetail) {
        $reader = New-Object System.IO.StreamReader($errorDetail.GetResponseStream())
        $errorBody = $reader.ReadToEnd()
        Write-Host "  错误详情: $errorBody" -ForegroundColor Red
    }
    exit
}

# 5. 验证权限
Write-Host "`n[5/5] 验证权限设置..." -ForegroundColor Yellow
try {
    $permissions = Invoke-RestMethod -Uri "$BASE_URL/document/permission/list/$docId" -Headers $adminHeaders
    Write-Host "✓ 获取权限列表成功" -ForegroundColor Green
    
    $userPerm = $permissions.data | Where-Object { $_.userId -eq $userId }
    if ($userPerm) {
        Write-Host "✓ 权限验证成功" -ForegroundColor Green
        Write-Host "  用户: $($userPerm.realName)" -ForegroundColor Gray
        Write-Host "  权限类型: $($userPerm.permissionType)" -ForegroundColor Gray
        
        if ($userPerm.permissionType -eq "edit") {
            Write-Host "✓ 权限类型正确" -ForegroundColor Green
        } else {
            Write-Host "✗ 权限类型不正确" -ForegroundColor Red
        }
    } else {
        Write-Host "✗ 未找到用户权限记录" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 验证失败: $($_.Exception.Message)" -ForegroundColor Red
}

# 测试完成
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试完成！" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan
