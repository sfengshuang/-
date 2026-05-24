# Test member task progress update permission
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Test: Member can update own task progress" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$BASE_URL = "http://localhost:8080"

# 1. Login as admin
Write-Host "`n[1/6] Login as admin..." -ForegroundColor Yellow
$adminLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$adminToken = $adminLogin.data.token
Write-Host "OK: admin login success" -ForegroundColor Green
$headers = @{'Authorization'="Bearer $adminToken"}

# 2. Get project list
Write-Host "`n[2/6] Get project list..." -ForegroundColor Yellow
$projects = Invoke-RestMethod -Uri "$BASE_URL/project/list" -Method GET -Headers $headers
$projectList = $projects.data | Where-Object { $_.status -eq 1 }

if ($projectList.Count -eq 0) {
    Write-Host "No approved project, creating test project..." -ForegroundColor Yellow
    $newProject = '{"name":"Permission Test Project","source":"test","description":"test","stage":"li项"}' 
    $null = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $headers -ContentType "application/json" -Body $newProject
    $projects = Invoke-RestMethod -Uri "$BASE_URL/project/list" -Method GET -Headers $headers
    $projectList = $projects.data | Select-Object -Last 1
}

$projectId = $projectList[0].id
Write-Host "OK: Using project ID=$projectId" -ForegroundColor Green

# 3. Login as test_member02
Write-Host "`n[3/6] Login as test_member02..." -ForegroundColor Yellow
$memberLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"test_member02","password":"123456"}'
$memberToken = $memberLogin.data.token
$memberId = $memberLogin.data.userInfo.id
Write-Host "OK: test_member02 ID=$memberId" -ForegroundColor Green

# 4. Create test task assigned to test_member02
Write-Host "`n[4/6] Create test task for member..." -ForegroundColor Yellow
$startDate = Get-Date -Format "yyyy-MM-dd"
$dueDate = (Get-Date).AddDays(30).ToString("yyyy-MM-dd")

$newTask = @{
    projectId = $projectId
    title = "Member Test Task"
    description = "Test task for member"
    assigneeId = $memberId
    priority = 2
    startDate = $startDate
    dueDate = $dueDate
} | ConvertTo-Json

$null = Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $headers -ContentType "application/json" -Body $newTask
Write-Host "OK: Task created" -ForegroundColor Green

# 5. Get task list
Write-Host "`n[5/6] Get task list..." -ForegroundColor Yellow
$taskListResult = Invoke-RestMethod -Uri "$BASE_URL/project/task/list/$projectId" -Method GET -Headers $headers
$tasks = $taskListResult.data.tasks
$testTask = $tasks | Where-Object { $_.title -eq "Member Test Task" } | Select-Object -First 1
if (-not $testTask) { $testTask = $tasks | Select-Object -Last 1 }

$taskId = $testTask.id
Write-Host "OK: Test task ID=$taskId, AssigneeID=$($testTask.assigneeId)" -ForegroundColor Green

# 6. KEY TEST: Member tries to update own task progress
# IMPORTANT: Use query parameters in URL, not body
Write-Host "`n[6/6] KEY TEST: Member updates own task..." -ForegroundColor Yellow
$memberHeaders = @{'Authorization'="Bearer $memberToken"}

try {
    # Call API with query parameters in URL
    $updateResult = Invoke-RestMethod -Uri "$BASE_URL/project/task/status/$taskId?status=1&progress=50" -Method PUT -Headers $memberHeaders -ContentType "application/json"
    
    Write-Host "`n========================================" -ForegroundColor Green
    Write-Host "SUCCESS: Member CAN update own task progress!" -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Green
    Write-Host "Response code=$($updateResult.code), message=$($updateResult.message)" -ForegroundColor White
    $testPassed = $true
} catch {
    $testPassed = $false
    Write-Host "`n========================================" -ForegroundColor Red
    Write-Host "FAILURE: Member CANNOT update own task!" -ForegroundColor Red
    Write-Host "========================================" -ForegroundColor Red
    Write-Host "Error: $($_.Exception.Message)" -ForegroundColor White
}

# Summary
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Summary" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

if ($testPassed) {
    Write-Host "PASS: Member can update own task progress" -ForegroundColor Green
} else {
    Write-Host "FAIL: Member cannot update own task progress" -ForegroundColor Red
}

Write-Host "`nPermission Matrix:" -ForegroundColor Cyan
Write-Host "  Role    | Own Task | Others Task" -ForegroundColor White
Write-Host "  --------|----------|------------" -ForegroundColor White
Write-Host "  admin   | OK       | OK" -ForegroundColor White
Write-Host "  leader  | OK       | OK" -ForegroundColor White
Write-Host "  core    | OK       | NO" -ForegroundColor White
Write-Host "  member  | OK       | NO" -ForegroundColor White

Write-Host "`nDone!" -ForegroundColor Cyan