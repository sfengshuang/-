Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  Project Member Management Test" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"

# Step 1: Login as admin
Write-Host "[1/5] Login as admin..." -ForegroundColor Yellow
$loginBody = @{username="admin"; password="123456"} | ConvertTo-Json
$loginResp = Invoke-WebRequest -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body $loginBody -UseBasicParsing
$token = ($loginResp.Content | ConvertFrom-Json).data.token
$adminHeaders = @{Authorization="Bearer $token"; "Content-Type"="application/json"}
Write-Host "  Login: PASS`n" -ForegroundColor Green

# Step 2: Get project list
Write-Host "[2/5] Get project list..." -ForegroundColor Yellow
$resp = Invoke-WebRequest -Uri "$baseUrl/project/list" -Headers $adminHeaders -UseBasicParsing
$projects = ($resp.Content | ConvertFrom-Json).data

if ($projects.Count -eq 0) {
    Write-Host "  No projects found!" -ForegroundColor Red
    exit 1
}

$projectId = $projects[0].id
Write-Host "  Found project: $($projects[0].name) (ID: $projectId)`n" -ForegroundColor Green

# Step 3: Get current members
Write-Host "[3/5] Get current members..." -ForegroundColor Yellow
$resp = Invoke-WebRequest -Uri "$baseUrl/project/$projectId/members" -Headers $adminHeaders -UseBasicParsing
$members = ($resp.Content | ConvertFrom-Json).data
Write-Host "  Current members: $($members.Count)`n" -ForegroundColor Green

# Step 4: Add new member
Write-Host "[4/5] Add new member..." -ForegroundColor Yellow

# Find a user who is not a member
$resp = Invoke-WebRequest -Uri "$baseUrl/system/user/page?current=1&size=10" -Headers $adminHeaders -UseBasicParsing
$users = ($resp.Content | ConvertFrom-Json).data.records

# Find first user not in current members
$memberUserIds = $members | ForEach-Object { $_.userId }
$newMember = $users | Where-Object { $_.id -notin $memberUserIds } | Select-Object -First 1

if ($null -eq $newMember) {
    Write-Host "  No available users to add" -ForegroundColor Yellow
} else {
    Write-Host "  Adding user: $($newMember.realName) (ID: $($newMember.id))" -ForegroundColor Gray
    
    $addMemberBody = @{
        userId = $newMember.id
        role = "member"
    } | ConvertTo-Json
    
    try {
        $resp = Invoke-WebRequest -Uri "$baseUrl/project/$projectId/member" -Method POST -Headers $adminHeaders -ContentType "application/json" -Body $addMemberBody -UseBasicParsing
        $result = $resp.Content | ConvertFrom-Json
        
        if ($result.code -eq 0) {
            Write-Host "  Add member: PASS`n" -ForegroundColor Green
        } else {
            Write-Host "  Add member: FAIL - $($result.message)`n" -ForegroundColor Red
        }
    } catch {
        Write-Host "  Add member: ERROR - $_`n" -ForegroundColor Red
    }
}

# Step 5: Verify member added
Write-Host "[5/5] Verify member list..." -ForegroundColor Yellow
$resp = Invoke-WebRequest -Uri "$baseUrl/project/$projectId/members" -Headers $adminHeaders -UseBasicParsing
$members = ($resp.Content | ConvertFrom-Json).data
Write-Host "  Total members after add: $($members.Count)" -ForegroundColor Green

Write-Host "`nMember List:" -ForegroundColor Cyan
foreach ($member in $members) {
    Write-Host "  - $($member.realName) ($($member.username)) - Role: $($member.role)" -ForegroundColor White
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  Test Complete!" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan
