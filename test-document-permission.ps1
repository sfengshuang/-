# 测试文档权限修改功能
# 使用方法：先重启后端服务，然后运行此脚本

$BASE_URL = "http://localhost:8080"
$ErrorActionPreference = "Stop"

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  文档权限修改功能测试" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# 1. 管理员登录
Write-Host "[1/6] 管理员登录..." -ForegroundColor Yellow
$adminLogin = @{
    username = "admin"
    password = "123456"
} | ConvertTo-Json

$adminResponse = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body $adminLogin
$adminToken = $adminResponse.data.token
Write-Host "✓ 管理员登录成功" -ForegroundColor Green
Write-Host "  Token: $($adminToken.Substring(0, 20))..." -ForegroundColor Gray

$adminHeaders = @{
    "Authorization" = "Bearer $adminToken"
    "Content-Type" = "application/json"
}

# 2. 获取文档列表
Write-Host "`n[2/6] 获取文档列表..." -ForegroundColor Yellow
$documents = Invoke-RestMethod -Uri "$BASE_URL/document/list" -Headers $adminHeaders
Write-Host "✓ 获取文档列表成功" -ForegroundColor Green
Write-Host "  文档数量: $($documents.data.Count)" -ForegroundColor Gray

if ($documents.data.Count -eq 0) {
    Write-Host "✗ 没有文档，无法测试" -ForegroundColor Red
    exit
}

# 选择第一个文档进行测试
$testDoc = $documents.data[0]
$docId = $testDoc.id
Write-Host "  测试文档ID: $docId" -ForegroundColor Gray
Write-Host "  文档标题: $($testDoc.title)" -ForegroundColor Gray
Write-Host "  当前访问级别: $($testDoc.accessLevel)" -ForegroundColor Gray
Write-Host "  当前协作编辑: $($testDoc.allowCollaboration)" -ForegroundColor Gray

# 3. 测试修改访问级别（team -> public）
Write-Host "`n[3/6] 测试修改访问级别（team -> public）..." -ForegroundColor Yellow
$updateAccessLevel = @{
    id = $docId
    accessLevel = "public"
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri "$BASE_URL/document" -Method PUT -Headers $adminHeaders -Body $updateAccessLevel
    Write-Host "✓ 访问级别修改成功" -ForegroundColor Green
    
    # 验证修改
    $docDetail = Invoke-RestMethod -Uri "$BASE_URL/document/$docId" -Headers $adminHeaders
    if ($docDetail.data.accessLevel -eq "public") {
        Write-Host "✓ 验证成功：访问级别已更新为 public" -ForegroundColor Green
    } else {
        Write-Host "✗ 验证失败：访问级别仍为 $($docDetail.data.accessLevel)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 访问级别修改失败: $($_.Exception.Message)" -ForegroundColor Red
}

# 4. 测试修改协作编辑开关（false -> true）
Write-Host "`n[4/6] 测试修改协作编辑开关（开启协作）..." -ForegroundColor Yellow
$updateCollaboration = @{
    id = $docId
    allowCollaboration = $true
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri "$BASE_URL/document" -Method PUT -Headers $adminHeaders -Body $updateCollaboration
    Write-Host "✓ 协作编辑开关修改成功" -ForegroundColor Green
    
    # 验证修改
    $docDetail = Invoke-RestMethod -Uri "$BASE_URL/document/$docId" -Headers $adminHeaders
    if ($docDetail.data.allowCollaboration -eq $true) {
        Write-Host "✓ 验证成功：协作编辑已开启" -ForegroundColor Green
    } else {
        Write-Host "✗ 验证失败：协作编辑状态为 $($docDetail.data.allowCollaboration)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 协作编辑开关修改失败: $($_.Exception.Message)" -ForegroundColor Red
}

# 5. 测试设置用户权限
Write-Host "`n[5/6] 测试设置用户权限..." -ForegroundColor Yellow

# 获取用户列表
$users = Invoke-RestMethod -Uri "$BASE_URL/team-member/users" -Headers $adminHeaders
if ($users.data.Count -gt 0) {
    $testUser = $users.data[0]
    $userId = $testUser.id
    Write-Host "  测试用户: $($testUser.realName) (ID: $userId)" -ForegroundColor Gray
    
    # 设置权限为 edit
    $setPermission = @{
        documentId = $docId
        userId = $userId
        permissionType = "edit"
    } | ConvertTo-Json
    
    try {
        $response = Invoke-RestMethod -Uri "$BASE_URL/document/permission" -Method POST -Headers $adminHeaders -Body $setPermission
        Write-Host "✓ 用户权限设置成功" -ForegroundColor Green
        
        # 验证权限
        $permissions = Invoke-RestMethod -Uri "$BASE_URL/document/permission/list/$docId" -Headers $adminHeaders
        $userPerm = $permissions.data | Where-Object { $_.userId -eq $userId }
        if ($userPerm -and $userPerm.permissionType -eq "edit") {
            Write-Host "✓ 验证成功：用户权限已设置为 edit" -ForegroundColor Green
        } else {
            Write-Host "✗ 验证失败：用户权限未正确设置" -ForegroundColor Red
        }
    } catch {
        Write-Host "✗ 用户权限设置失败: $($_.Exception.Message)" -ForegroundColor Red
    }
} else {
    Write-Host "⚠ 没有用户，跳过用户权限测试" -ForegroundColor Yellow
}

# 6. 测试同时修改多个字段
Write-Host "`n[6/6] 测试同时修改访问级别和协作编辑..." -ForegroundColor Yellow
$updateMultiple = @{
    id = $docId
    accessLevel = "team"
    allowCollaboration = $false
} | ConvertTo-Json

try {
    $response = Invoke-RestMethod -Uri "$BASE_URL/document" -Method PUT -Headers $adminHeaders -Body $updateMultiple
    Write-Host "✓ 多字段修改成功" -ForegroundColor Green
    
    # 验证修改
    $docDetail = Invoke-RestMethod -Uri "$BASE_URL/document/$docId" -Headers $adminHeaders
    if ($docDetail.data.accessLevel -eq "team" -and $docDetail.data.allowCollaboration -eq $false) {
        Write-Host "✓ 验证成功：访问级别=team，协作编辑=false" -ForegroundColor Green
    } else {
        Write-Host "✗ 验证失败：访问级别=$($docDetail.data.accessLevel)，协作编辑=$($docDetail.data.allowCollaboration)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 多字段修改失败: $($_.Exception.Message)" -ForegroundColor Red
}

# 测试完成
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试完成！" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan
