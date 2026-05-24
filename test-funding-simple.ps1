# 经费管理API测试脚本（简化版）

Write-Host "=== 经费管理API测试 ===" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"

# 1. 登录
Write-Host "`n1. 登录..." -ForegroundColor Yellow
$loginBody = '{"username":"admin","password":"admin123"}'
$loginResult = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method Post -ContentType "application/json" -Body $loginBody
$token = $loginResult.data.token
$headers = @{"Authorization"="Bearer $token"}
Write-Host "✓ 登录成功" -ForegroundColor Green

# 2. 查询数据库中的项目
Write-Host "`n2. 查询项目..." -ForegroundColor Yellow
mysql -u root -p147956 research_system -e "SELECT id, name, total_funding FROM project LIMIT 5;" 2>$null

# 3. 测试经费统计API（使用项目ID=1）
Write-Host "`n3. 测试经费统计API..." -ForegroundColor Yellow
try {
    $stats = Invoke-RestMethod -Uri "$baseUrl/funding/statistics/1" -Method Get -Headers $headers
    Write-Host "✓ 经费统计:" -ForegroundColor Green
    Write-Host "  总经费: $($stats.data.totalFunding)" -ForegroundColor Gray
    Write-Host "  已使用: $($stats.data.usedFunding)" -ForegroundColor Gray
    Write-Host "  剩余: $($stats.data.remainingFunding)" -ForegroundColor Gray
} catch {
    Write-Host "✗ 统计API失败: $_" -ForegroundColor Red
}

# 4. 测试经费报表API
Write-Host "`n4. 测试经费报表API..." -ForegroundColor Yellow
try {
    $report = Invoke-RestMethod -Uri "$baseUrl/funding/report/1" -Method Get -Headers $headers
    Write-Host "✓ 经费报表:" -ForegroundColor Green
    Write-Host "  概览:" -ForegroundColor Cyan
    Write-Host "    总经费: $($report.data.overview.totalFunding)" -ForegroundColor Gray
    Write-Host "    使用率: $($report.data.overview.usageRate)%" -ForegroundColor Gray
    Write-Host "  审批状态:" -ForegroundColor Cyan
    Write-Host "    待审核: $($report.data.statusStats.pending)" -ForegroundColor Gray
    Write-Host "    已通过: $($report.data.statusStats.adminApproved)" -ForegroundColor Gray
} catch {
    Write-Host "✗ 报表API失败: $_" -ForegroundColor Red
}

# 5. 测试报销列表
Write-Host "`n5. 测试报销列表API..." -ForegroundColor Yellow
try {
    $expenses = Invoke-RestMethod -Uri "$baseUrl/funding/expense/list?projectId=1" -Method Get -Headers $headers
    Write-Host "✓ 报销数量: $($expenses.data.Count)" -ForegroundColor Green
} catch {
    Write-Host "✗ 报销列表失败: $_" -ForegroundColor Red
}

# 6. 创建报销申请
Write-Host "`n6. 创建报销申请..." -ForegroundColor Yellow
$expenseBody = '{"projectId":1,"category":"设备费","amount":5000,"description":"测试报销"}'
try {
    Invoke-RestMethod -Uri "$baseUrl/funding/expense" -Method Post -ContentType "application/json" -Body $expenseBody -Headers $headers | Out-Null
    Write-Host "✓ 报销申请创建成功" -ForegroundColor Green
} catch {
    Write-Host "✗ 创建失败: $_" -ForegroundColor Red
}

Write-Host "`n=== 测试完成 ===" -ForegroundColor Cyan
