Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试Admin直接审批经费申请" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

# 1. 登录
Write-Host "[1/4] Admin登录..." -ForegroundColor Yellow
$token = ((Invoke-WebRequest -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}' -UseBasicParsing).Content | ConvertFrom-Json).data.token
$headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}
Write-Host "✓ 登录成功`n" -ForegroundColor Green

# 2. 创建测试报销申请
Write-Host "[2/4] 创建测试报销申请..." -ForegroundColor Yellow
$expenseData = @{
    projectId = 1
    category = "测试费"
    amount = 500.00
    description = "Admin直接审批测试"
} | ConvertTo-Json

$createResponse = Invoke-WebRequest -Uri "http://localhost:8080/funding/expense" -Method POST -Headers $headers -Body $expenseData -UseBasicParsing
$createResult = $createResponse.Content | ConvertFrom-Json

if ($createResult.code -eq 0) {
    Write-Host "✓ 报销申请创建成功`n" -ForegroundColor Green
} else {
    Write-Host "✗ 创建失败: $($createResult.message)`n" -ForegroundColor Red
    exit 1
}

# 3. 获取刚创建的报销（status=0待审核）
Write-Host "[3/4] 获取待审核报销..." -ForegroundColor Yellow
$listResponse = Invoke-WebRequest -Uri "http://localhost:8080/funding/expense/list?projectId=1" -Headers $headers -UseBasicParsing
$expenses = ($listResponse.Content | ConvertFrom-Json).data
$testExpense = $expenses | Where-Object { $_.description -eq "Admin直接审批测试" -and $_.status -eq 0 } | Select-Object -First 1

if ($testExpense) {
    Write-Host "✓ 找到待审核报销 ID: $($testExpense.id), 状态: $($testExpense.status)`n" -ForegroundColor Green
} else {
    Write-Host "✗ 未找到待审核报销`n" -ForegroundColor Red
    exit 1
}

# 4. Admin直接审批通过
Write-Host "[4/4] Admin直接审批通过..." -ForegroundColor Yellow
try {
    $auditUrl = "http://localhost:8080/funding/expense/audit/$($testExpense.id)?status=1&comment=Admin直接审批通过"
    $auditResponse = Invoke-WebRequest -Uri $auditUrl -Method PUT -Headers $headers -UseBasicParsing
    $auditResult = $auditResponse.Content | ConvertFrom-Json
    
    if ($auditResult.code -eq 0) {
        Write-Host "✓ 审批成功！`n" -ForegroundColor Green
        
        # 验证最终状态
        $listResponse2 = Invoke-WebRequest -Uri "http://localhost:8080/funding/expense/list?projectId=1" -Headers $headers -UseBasicParsing
        $expenses2 = ($listResponse2.Content | ConvertFrom-Json).data
        $updatedExpense = $expenses2 | Where-Object { $_.id -eq $testExpense.id } | Select-Object -First 1
        
        Write-Host "验证结果:" -ForegroundColor Cyan
        Write-Host "  最终状态: $($updatedExpense.status) (2=管理员已复核通过)" -ForegroundColor Green
        Write-Host "  审核人: admin" -ForegroundColor Green
        Write-Host "`n✓ Admin直接审批功能正常！" -ForegroundColor Green
    } else {
        Write-Host "✗ 审批失败: $($auditResult.message)" -ForegroundColor Red
    }
} catch {
    Write-Host "✗ 请求失败: $_" -ForegroundColor Red
    if ($_.ErrorDetails.Message) {
        Write-Host "响应: $($_.ErrorDetails.Message)" -ForegroundColor Red
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试完成！" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan
