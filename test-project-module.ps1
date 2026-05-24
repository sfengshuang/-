# 项目管理模块测试脚本

Write-Host "=== 项目管理模块测试 ===" -ForegroundColor Cyan

# 1. 登录获取token
Write-Host "`n1. 测试登录..." -ForegroundColor Yellow
$loginResponse = Invoke-RestMethod -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$token = $loginResponse.data.token
Write-Host "✓ 登录成功，获取token" -ForegroundColor Green

$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}

# 2. 获取项目列表
Write-Host "`n2. 获取项目列表..." -ForegroundColor Yellow
$projects = Invoke-RestMethod -Uri "http://localhost:8080/project/list" -Headers $headers
Write-Host "✓ 项目数量: $($projects.data.Count)" -ForegroundColor Green

if ($projects.data.Count -gt 0) {
    $projectId = $projects.data[0].id
    Write-Host "  测试项目ID: $projectId" -ForegroundColor Gray
    
    # 3. 获取项目详情
    Write-Host "`n3. 获取项目详情..." -ForegroundColor Yellow
    $detail = Invoke-RestMethod -Uri "http://localhost:8080/project/$projectId" -Headers $headers
    Write-Host "✓ 项目详情获取成功" -ForegroundColor Green
    Write-Host "  - 项目名称: $($detail.data.project.name)" -ForegroundColor Gray
    Write-Host "  - 任务总数: $($detail.data.taskStats.total)" -ForegroundColor Gray
    Write-Host "  - 完成率: $($detail.data.taskStats.completionRate)%" -ForegroundColor Gray
    Write-Host "  - 团队成员: $($detail.data.members.Count)人" -ForegroundColor Gray
    Write-Host "  - 经费总额: ¥$($detail.data.fundingStats.totalFunding)" -ForegroundColor Gray
    
    # 4. 获取任务列表
    Write-Host "`n4. 获取任务列表..." -ForegroundColor Yellow
    $tasks = Invoke-RestMethod -Uri "http://localhost:8080/project/task/list/$projectId" -Headers $headers
    Write-Host "✓ 任务列表获取成功" -ForegroundColor Green
    Write-Host "  - 任务数: $($tasks.data.tasks.Count)" -ForegroundColor Gray
    Write-Host "  - 未开始: $($tasks.data.statistics.notStarted)" -ForegroundColor Gray
    Write-Host "  - 进行中: $($tasks.data.statistics.inProgress)" -ForegroundColor Gray
    Write-Host "  - 已完成: $($tasks.data.statistics.completed)" -ForegroundColor Gray
    
    # 5. 创建新任务
    Write-Host "`n5. 创建新任务..." -ForegroundColor Yellow
    $newTask = @{
        projectId = $projectId
        title = "测试任务-$(Get-Date -Format 'yyyyMMddHHmmss')"
        description = "这是一个测试任务"
        assigneeId = 5
        priority = 2
        startDate = "2024-01-01"
        dueDate = "2024-12-31"
    } | ConvertTo-Json
    
    Invoke-RestMethod -Uri "http://localhost:8080/project/task" -Method POST -Headers $headers -Body $newTask | Out-Null
    Write-Host "✓ 任务创建成功" -ForegroundColor Green
    
    # 6. 验证进度自动计算
    Write-Host "`n6. 验证进度自动计算..." -ForegroundColor Yellow
    $detailAfter = Invoke-RestMethod -Uri "http://localhost:8080/project/$projectId" -Headers $headers
    Write-Host "✓ 项目进度: $($detailAfter.data.project.progress)%" -ForegroundColor Green
    Write-Host "✓ 项目阶段: $($detailAfter.data.project.stage)" -ForegroundColor Green
}

Write-Host "`n=== 测试完成 ===" -ForegroundColor Cyan
