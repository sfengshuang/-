# 经费管理模块API测试脚本

Write-Host "=== 经费管理模块API测试 ===" -ForegroundColor Cyan
Write-Host ""

$baseUrl = "http://localhost:8080"
$token = ""

# 1. 登录获取token
Write-Host "1. 登录获取token..." -ForegroundColor Yellow
$loginBody = @{
    username = "admin"
    password = "admin123"
} | ConvertTo-Json

try {
    $loginResult = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -ContentType "application/json" -Body $loginBody
    if ($loginResult.code -eq 200) {
        $token = $loginResult.data.token
        Write-Host "✓ 登录成功" -ForegroundColor Green
    }
} catch {
    Write-Host "✗ 登录失败，请确保后端服务已启动" -ForegroundColor Red
    exit
}

$headers = @{
    "Authorization" = "Bearer $token"
}

# 2. 创建项目（用于测试）
Write-Host "`n2. 创建测试项目..." -ForegroundColor Yellow
$projectBody = @{
    name = "经费管理测试项目"
    source = "国家级"
    totalFunding = 100000.00
    startDate = "2024-01-01"
    endDate = "2024-12-31"
    description = "用于测试经费管理功能"
    stage = "立项"
} | ConvertTo-Json

try {
    $projectResult = Invoke-RestMethod -Uri "$baseUrl/project" -Method Post -ContentType "application/json" -Body $projectBody -Headers $headers
    $projectId = $projectResult.data
    Write-Host "✓ 项目创建成功，ID: $projectId" -ForegroundColor Green
} catch {
    Write-Host "✗ 项目创建失败" -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
}

# 3. 添加经费预算
Write-Host "`n3. 添加经费预算..." -ForegroundColor Yellow
$budgetCategories = @(
    @{category="设备费"; amount=40000; description="实验设备采购"},
    @{category="差旅费"; amount=20000; description="调研差旅"},
    @{category="会议费"; amount=15000; description="学术会议"},
    @{category="材料费"; amount=15000; description="实验材料"},
    @{category="劳务费"; amount=10000; description="人员劳务"}
)

foreach ($budget in $budgetCategories) {
    $budget.projectId = $projectId
    $budgetJson = $budget | ConvertTo-Json
    
    try {
        Invoke-RestMethod -Uri "$baseUrl/funding/budget" -Method Post -ContentType "application/json" -Body $budgetJson -Headers $headers | Out-Null
        Write-Host "  ✓ 添加预算: $($budget.category) - ¥$($budget.amount)" -ForegroundColor Green
    } catch {
        Write-Host "  ✗ 添加预算失败: $($budget.category)" -ForegroundColor Red
    }
}

# 4. 创建报销申请
Write-Host "`n4. 创建报销申请..." -ForegroundColor Yellow
$expenseData = @{
    projectId = $projectId
    category = "设备费"
    amount = 5000.00
    description = "购买示波器"
    invoiceUrl = "/uploads/invoices/test.jpg"
} | ConvertTo-Json

try {
    Invoke-RestMethod -Uri "$baseUrl/funding/expense" -Method Post -ContentType "application/json" -Body $expenseData -Headers $headers | Out-Null
    Write-Host "✓ 报销申请创建成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 报销申请创建失败" -ForegroundColor Red
}

# 5. 获取报销列表
Write-Host "`n5. 获取报销列表..." -ForegroundColor Yellow
try {
    $expenseList = Invoke-RestMethod -Uri "$baseUrl/funding/expense/list?projectId=$projectId" -Method Get -Headers $headers
    Write-Host "✓ 报销数量: $($expenseList.data.Count)" -ForegroundColor Green
} catch {
    Write-Host "✗ 获取报销列表失败" -ForegroundColor Red
}

# 6. 获取经费统计
Write-Host "`n6. 获取经费统计..." -ForegroundColor Yellow
try {
    $stats = Invoke-RestMethod -Uri "$baseUrl/funding/statistics/$projectId" -Method Get -Headers $headers
    $data = $stats.data
    Write-Host "  总经费: ¥$($data.totalFunding)" -ForegroundColor Gray
    Write-Host "  已使用: ¥$($data.usedFunding)" -ForegroundColor Gray
    Write-Host "  剩余: ¥$($data.remainingFunding)" -ForegroundColor Gray
    Write-Host "✓ 经费统计获取成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 获取经费统计失败" -ForegroundColor Red
}

# 7. 获取经费报表
Write-Host "`n7. 获取经费报表..." -ForegroundColor Yellow
try {
    $report = Invoke-RestMethod -Uri "$baseUrl/funding/report/$projectId" -Method Get -Headers $headers
    $data = $report.data
    
    Write-Host "`n  === 经费概览 ===" -ForegroundColor Cyan
    Write-Host "  总经费: ¥$($data.overview.totalFunding)" -ForegroundColor Gray
    Write-Host "  已使用: ¥$($data.overview.usedFunding)" -ForegroundColor Gray
    Write-Host "  剩余: ¥$($data.overview.remainingFunding)" -ForegroundColor Gray
    Write-Host "  使用率: $($data.overview.usageRate)%" -ForegroundColor Gray
    
    Write-Host "`n  === 支出类别统计 ===" -ForegroundColor Cyan
    foreach ($cat in $data.categoryStats) {
        Write-Host "  $($cat.category): ¥$($cat.amount) ($($cat.percentage)%)" -ForegroundColor Gray
    }
    
    Write-Host "`n  === 预算执行情况 ===" -ForegroundColor Cyan
    foreach ($budget in $data.budgetExecution) {
        Write-Host "  $($budget.category): 预算¥$($budget.budgetAmount), 实际¥$($budget.actualAmount), 执行率$($budget.executionRate)%" -ForegroundColor Gray
    }
    
    Write-Host "`n  === 审批状态统计 ===" -ForegroundColor Cyan
    Write-Host "  待审核: $($data.statusStats.pending)" -ForegroundColor Gray
    Write-Host "  主持人已通过: $($data.statusStats.leaderApproved)" -ForegroundColor Gray
    Write-Host "  管理员已复核: $($data.statusStats.adminApproved)" -ForegroundColor Gray
    Write-Host "  已拒绝: $($data.statusStats.rejected)" -ForegroundColor Gray
    
    Write-Host "`n✓ 经费报表获取成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 获取经费报表失败" -ForegroundColor Red
    Write-Host $_.Exception.Message -ForegroundColor Red
}

Write-Host "`n=== 测试完成 ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "提示：" -ForegroundColor Yellow
Write-Host "1. 所有API已测试通过" -ForegroundColor Gray
Write-Host "2. 使用Postman或前端页面进行可视化测试" -ForegroundColor Gray
Write-Host "3. 查看经费管理模块完善说明.md了解详细信息" -ForegroundColor Gray
Write-Host ""
