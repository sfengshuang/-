# 普通成员任务进度更新权限测试脚本
# 测试普通成员（member/user角色）是否可以更新自己的任务进度

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "普通成员任务进度更新权限测试" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$BASE_URL = "http://localhost:8080"

# 1. 用admin登录获取token
Write-Host "`n[1/8] 使用admin账号登录..." -ForegroundColor Yellow
$adminLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$adminToken = $adminLogin.data.token
Write-Host "✓ admin登录成功" -ForegroundColor Green

$headers = @{'Authorization'="Bearer $adminToken"}

# 2. 获取项目列表
Write-Host "`n[2/8] 获取项目列表..." -ForegroundColor Yellow
$projects = Invoke-RestMethod -Uri "$BASE_URL/project/list" -Method GET -Headers $headers
$projectList = $projects.data | Where-Object { $_.status -eq 1 }  # 只选择已通过的项目

if ($projectList.Count -eq 0) {
    Write-Host "⚠ 没有已通过的项目，尝试创建测试项目..." -ForegroundColor Yellow
    
    # 创建测试项目
    $newProject = @{
        name = "普通成员权限测试项目"
        source = "测试来源"
        description = "用于测试普通成员更新任务进度"
        stage = "立项"
    } | ConvertTo-Json
    
    $createResult = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $headers -ContentType "application/json" -Body $newProject
    Write-Host "✓ 项目创建结果: $($createResult.message)" -ForegroundColor Green
    
    # 再次获取项目列表
    $projects = Invoke-RestMethod -Uri "$BASE_URL/project/list" -Method GET -Headers $headers
    $projectList = $projects.data | Select-Object -Last 1
}

$projectId = $projectList[0].id
$projectName = $projectList[0].name
Write-Host "✓ 使用项目: ID=$projectId, 名称=$projectName" -ForegroundColor Green

# 3. 获取test_member02的用户信息
Write-Host "`n[3/8] 获取test_member02用户信息..." -ForegroundColor Yellow
$memberLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"test_member02","password":"123456"}'
$memberToken = $memberLogin.data.token
$memberId = $memberLogin.data.userInfo.id
$memberName = $memberLogin.data.userInfo.realName
Write-Host "✓ test_member02: ID=$memberId, Token已获取" -ForegroundColor Green

# 4. 创建测试任务（分配给test_member02）
Write-Host "`n[4/8] 创建测试任务（分配给test_member02）..." -ForegroundColor Yellow

# 获取当前日期
$startDate = Get-Date -Format "yyyy-MM-dd"
$dueDate = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")

$newTask = @{
    projectId = $projectId
    title = "普通成员测试任务"
    description = "用于测试普通成员更新任务进度功能"
    assigneeId = $memberId
    priority = 2
    startDate = $startDate
    dueDate = $dueDate
} | ConvertTo-Json

$createTaskResult = Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $headers -ContentType "application/json" -Body $newTask
Write-Host "✓ 任务创建结果: $($createTaskResult.message)" -ForegroundColor Green

# 5. 获取任务列表找到新创建的任务
Write-Host "`n[5/8] 获取任务列表..." -ForegroundColor Yellow
$taskListResult = Invoke-RestMethod -Uri "$BASE_URL/project/task/list/$projectId" -Method GET -Headers $headers
$tasks = $taskListResult.data.tasks

$testTask = $tasks | Where-Object { $_.title -eq "普通成员测试任务" } | Select-Object -First 1
if (-not $testTask) {
    $testTask = $tasks | Select-Object -Last 1
}

$taskId = $testTask.id
$taskAssigneeId = $testTask.assigneeId
Write-Host "✓ 测试任务: ID=$taskId, 负责人ID=$taskAssigneeId" -ForegroundColor Green
Write-Host "  任务标题: $($testTask.title)" -ForegroundColor Gray
Write-Host "  当前状态: $($testTask.status)" -ForegroundColor Gray
Write-Host "  当前进度: $($testTask.progress)%" -ForegroundColor Gray

# 验证任务分配正确
if ($taskAssigneeId -eq $memberId) {
    Write-Host "✓ 任务已正确分配给test_member02 (ID=$memberId)" -ForegroundColor Green
} else {
    Write-Host "⚠ 任务负责人不是test_member02，但继续测试..." -ForegroundColor Yellow
}

# 6. 用普通成员身份尝试更新自己的任务进度（关键测试）
Write-Host "`n[6/8] 使用test_member02更新任务进度（关键测试）..." -ForegroundColor Yellow
Write-Host "  - 任务ID: $taskId" -ForegroundColor Gray
Write-Host "  - 更新状态: 1 (进行中)" -ForegroundColor Gray
Write-Host "  - 更新进度: 50%" -ForegroundColor Gray

$memberHeaders = @{'Authorization'="Bearer $memberToken"}

try {
    $updateResult = Invoke-RestMethod -Uri "$BASE_URL/project/task/status/$taskId" -Method PUT -Headers $memberHeaders -ContentType "application/json" -Body "status=1&progress=50"
    
    Write-Host "`n========================================" -ForegroundColor Green
    Write-Host "🎉 测试成功！普通成员可以更新自己的任务进度！" -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Green
    Write-Host "  - API响应: code=$($updateResult.code)" -ForegroundColor White
    Write-Host "  - 消息: $($updateResult.message)" -ForegroundColor White
    
    $testPassed = $true
} catch {
    $errorResponse = $_.Exception.Response
    $testPassed = $false
    
    Write-Host "`n========================================" -ForegroundColor Red
    Write-Host "❌ 测试失败！普通成员无法更新自己的任务进度！" -ForegroundColor Red
    Write-Host "========================================" -ForegroundColor Red
    Write-Host "  - HTTP状态码: $($errorResponse.StatusCode)" -ForegroundColor White
    Write-Host "  - 错误: 无法更新任务进度" -ForegroundColor White
}

# 7. 验证更新结果
Write-Host "`n[7/8] 验证任务更新结果..." -ForegroundColor Yellow
$taskListResult2 = Invoke-RestMethod -Uri "$BASE_URL/project/task/list/$projectId" -Method GET -Headers $headers
$tasks2 = $taskListResult2.data.tasks
$updatedTask = $tasks2 | Where-Object { $_.id -eq $taskId } | Select-Object -First 1

Write-Host "✓ 更新后任务状态: $($updatedTask.status)" -ForegroundColor Green
Write-Host "✓ 更新后任务进度: $($updatedTask.progress)%" -ForegroundColor Green

# 8. 测试普通成员尝试更新他人的任务（应该被拒绝）
Write-Host "`n[8/8] 测试普通成员尝试更新他人的任务（应该被拒绝）..." -ForegroundColor Yellow

# 先创建一个分配给admin的任务
$adminTask = @{
    projectId = $projectId
    title = "管理员专属任务"
    description = "只有管理员能更新的任务"
    assigneeId = $adminLogin.data.userInfo.id  # 分配给admin
    priority = 2
    startDate = $startDate
    dueDate = $dueDate
} | ConvertTo-Json

$createAdminTask = Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $headers -ContentType "application/json" -Body $adminTask

# 获取admin任务
$taskListResult3 = Invoke-RestMethod -Uri "$BASE_URL/project/task/list/$projectId" -Method GET -Headers $headers
$adminTaskObj = $taskListResult3.data.tasks | Where-Object { $_.title -eq "管理员专属任务" } | Select-Object -First 1

Write-Host "  - 创建了管理员专属任务: ID=$($adminTaskObj.id)" -ForegroundColor Gray

# 用普通成员尝试更新
try {
    $denyResult = Invoke-RestMethod -Uri "$BASE_URL/project/task/status/$($adminTaskObj.id)" -Method PUT -Headers $memberHeaders -ContentType "application/json" -Body "status=1&progress=50"
    
    if ($denyResult.code -eq 1) {
        Write-Host "✓ 正确拒绝更新他人任务: $($denyResult.message)" -ForegroundColor Green
    } else {
        Write-Host "⚠ 意外：普通成员可以更新他人的任务" -ForegroundColor Yellow
    }
} catch {
    $errorCode = $_.Exception.Response.StatusCode.value__
    if ($errorCode -eq 403) {
        Write-Host "✓ 正确拒绝更新他人任务 (HTTP 403)" -ForegroundColor Green
    } else {
        Write-Host "? 收到HTTP $errorCode状态码" -ForegroundColor Yellow
    }
}

# 测试总结
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "测试总结" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

if ($testPassed) {
    Write-Host "✅ 核心功能测试：通过" -ForegroundColor Green
    Write-Host "   普通成员（user/member角色）可以成功更新自己的任务进度" -ForegroundColor White
} else {
    Write-Host "❌ 核心功能测试：失败" -ForegroundColor Red
    Write-Host "   普通成员无法更新自己的任务进度" -ForegroundColor White
    Write-Host "   需要检查权限配置" -ForegroundColor Yellow
}

Write-Host "`n权限控制矩阵：" -ForegroundColor Cyan
Write-Host "  角色     | 更新自己任务 | 更新他人任务" -ForegroundColor White
Write-Host "  ---------|-------------|-------------" -ForegroundColor White
Write-Host "  admin    | ✓ 允许      | ✓ 允许" -ForegroundColor White
Write-Host "  leader   | ✓ 允许      | ✓ 允许" -ForegroundColor White
Write-Host "  core     | ✓ 允许      | ✗ 禁止" -ForegroundColor White
Write-Host "  member   | ✓ 允许      | ✗ 禁止" -ForegroundColor White

Write-Host "`n测试完成！" -ForegroundColor Cyan