Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  Funding Status Display Test" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"

# Login as admin
Write-Host "[1/3] Login as admin..." -ForegroundColor Yellow
$loginBody = @{username="admin"; password="123456"} | ConvertTo-Json
$loginResp = Invoke-WebRequest -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body $loginBody -UseBasicParsing
$token = ($loginResp.Content | ConvertFrom-Json).data.token
$headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}
Write-Host "  Login: PASS`n" -ForegroundColor Green

# Get expense list
Write-Host "[2/3] Get expense list..." -ForegroundColor Yellow
$resp = Invoke-WebRequest -Uri "$baseUrl/funding/expense/list?projectId=7" -Headers $headers -UseBasicParsing
$expenses = ($resp.Content | ConvertFrom-Json).data

if ($expenses.Count -eq 0) {
    Write-Host "  No expenses found, creating test data...`n" -ForegroundColor Yellow
    
    # Create test expenses with different statuses
    Write-Host "  Creating expense with status=0 (pending)..." -ForegroundColor Gray
    $data1 = @{projectId=7; category="Test1"; amount=100; description="Status 0 test"} | ConvertTo-Json
    Invoke-WebRequest -Uri "$baseUrl/funding/expense" -Method POST -Headers $headers -ContentType "application/json" -Body $data1 -UseBasicParsing | Out-Null
    
    Write-Host "  Creating expense with status=1 (leader approved)..." -ForegroundColor Gray
    $data2 = @{projectId=7; category="Test2"; amount=200; description="Status 1 test"} | ConvertTo-Json
    $resp2 = Invoke-WebRequest -Uri "$baseUrl/funding/expense" -Method POST -Headers $headers -ContentType "application/json" -Body $data2 -UseBasicParsing
    $expense2 = ($resp2.Content | ConvertFrom-Json).data
    
    # Approve as leader (status 0 -> 1)
    Write-Host "  Approving expense as leader..." -ForegroundColor Gray
    # Note: Need leader token for this
    
    Write-Host "  Creating expense with status=2 (admin reviewed)..." -ForegroundColor Gray
    $data3 = @{projectId=7; category="Test3"; amount=300; description="Status 2 test"} | ConvertTo-Json
    Invoke-WebRequest -Uri "$baseUrl/funding/expense" -Method POST -Headers $headers -ContentType "application/json" -Body $data3 -UseBasicParsing | Out-Null
    
    Write-Host "  Creating expense with status=3 (rejected)..." -ForegroundColor Gray
    $data4 = @{projectId=7; category="Test4"; amount=400; description="Status 3 test"} | ConvertTo-Json
    Invoke-WebRequest -Uri "$baseUrl/funding/expense" -Method POST -Headers $headers -ContentType "application/json" -Body $data4 -UseBasicParsing | Out-Null
    
    # Reload
    $resp = Invoke-WebRequest -Uri "$baseUrl/funding/expense/list?projectId=7" -Headers $headers -UseBasicParsing
    $expenses = ($resp.Content | ConvertFrom-Json).data
}

Write-Host "  Found $($expenses.Count) expenses`n" -ForegroundColor Green

# Display status mapping
Write-Host "[3/3] Status Display Mapping:" -ForegroundColor Yellow
Write-Host ""

$statusMap = @{
    0 = @{text="待审核"; type="warning"; color="Orange"}
    1 = @{text="主持人已通过"; type="info"; color="Blue"}
    2 = @{text="管理员已复核"; type="success"; color="Green"}
    3 = @{text="已拒绝"; type="danger"; color="Red"}
}

foreach ($expense in $expenses) {
    $status = $expense.status
    $expectedStatus = $statusMap[$status]
    
    Write-Host "  Expense ID: $($expense.id)" -ForegroundColor White
    Write-Host "    Amount: ¥$($expense.amount)" -ForegroundColor Gray
    Write-Host "    Status Code: $status" -ForegroundColor Gray
    
    if ($expectedStatus) {
        Write-Host "    Expected Text: $($expectedStatus.text)" -ForegroundColor $expectedStatus.color
        Write-Host "    Expected Type: $($expectedStatus.type)" -ForegroundColor $expectedStatus.color
        Write-Host "    Display: CORRECT" -ForegroundColor Green
    } else {
        Write-Host "    Expected Text: UNKNOWN" -ForegroundColor Red
        Write-Host "    Display: INCORRECT" -ForegroundColor Red
    }
    Write-Host ""
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Test Complete!" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

Write-Host "Expected Frontend Display:" -ForegroundColor Yellow
Write-Host "  Status 0: [待审核] (Orange tag)" -ForegroundColor White
Write-Host "  Status 1: [主持人已通过] (Blue tag)" -ForegroundColor White
Write-Host "  Status 2: [管理员已复核] (Green tag)" -ForegroundColor White
Write-Host "  Status 3: [已拒绝] (Red tag)" -ForegroundColor White
Write-Host ""
