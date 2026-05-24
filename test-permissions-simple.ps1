Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  UI Permission Test" -ForegroundColor Cyan
Write-Host "========================================`n" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"
$frontendUrl = "http://localhost:5173"

# Test users
$users = @(
    @{username="admin"; password="123456"; role="admin"; desc="System Admin"},
    @{username="test_leader"; password="123456"; role="leader"; desc="Project Leader"},
    @{username="test_core"; password="123456"; role="core"; desc="Core Member"},
    @{username="test_member"; password="123456"; role="member"; desc="Member"}
)

$allPassed = $true

foreach ($user in $users) {
    Write-Host "`n[$($user.role)] $($user.desc)" -ForegroundColor Yellow
    Write-Host "Username: $($user.username)" -ForegroundColor Gray
    
    # Login
    try {
        $loginBody = @{username=$user.username; password=$user.password} | ConvertTo-Json
        $loginResp = Invoke-WebRequest -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body $loginBody -UseBasicParsing
        $token = ($loginResp.Content | ConvertFrom-Json).data.token
        $headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}
        Write-Host "  Login: PASS" -ForegroundColor Green
    } catch {
        Write-Host "  Login: FAIL" -ForegroundColor Red
        $allPassed = $false
        continue
    }
    
    # Test 1: System Management API
    try {
        $resp = Invoke-WebRequest -Uri "$baseUrl/system/user/page?current=1&size=1" -Headers $headers -UseBasicParsing
        if ($user.role -eq "admin") {
            Write-Host "  System API: PASS (allowed)" -ForegroundColor Green
        } else {
            Write-Host "  System API: FAIL (should be denied)" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 403 -and $user.role -ne "admin") {
            Write-Host "  System API: PASS (denied as expected)" -ForegroundColor Green
        } elseif ($statusCode -eq 403 -and $user.role -eq "admin") {
            Write-Host "  System API: FAIL (admin should have access)" -ForegroundColor Red
            $allPassed = $false
        } else {
            Write-Host "  System API: ERROR ($statusCode)" -ForegroundColor Yellow
        }
    }
    
    # Test 2: Project List API (all roles should access)
    try {
        $resp = Invoke-WebRequest -Uri "$baseUrl/project/list" -Headers $headers -UseBasicParsing
        Write-Host "  Project List API: PASS" -ForegroundColor Green
    } catch {
        Write-Host "  Project List API: FAIL" -ForegroundColor Red
        $allPassed = $false
    }
    
    # Test 3: Create Project API
    try {
        $projectData = @{name="Test Project"; source="Test"; stage="立项"; startDate="2026-01-01"; endDate="2026-12-31"; totalFunding=10000} | ConvertTo-Json
        $resp = Invoke-WebRequest -Uri "$baseUrl/project" -Method POST -Headers $headers -ContentType "application/json" -Body $projectData -UseBasicParsing
        if ($user.role -eq "admin" -or $user.role -eq "leader") {
            Write-Host "  Create Project API: PASS (allowed)" -ForegroundColor Green
        } else {
            Write-Host "  Create Project API: FAIL (should be denied)" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        if ($statusCode -eq 403 -and $user.role -ne "admin" -and $user.role -ne "leader") {
            Write-Host "  Create Project API: PASS (denied as expected)" -ForegroundColor Green
        } elseif ($statusCode -eq 403 -and ($user.role -eq "admin" -or $user.role -eq "leader")) {
            Write-Host "  Create Project API: FAIL (should be allowed)" -ForegroundColor Red
            $allPassed = $false
        } else {
            Write-Host "  Create Project API: ERROR ($statusCode)" -ForegroundColor Yellow
        }
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
if ($allPassed) {
    Write-Host "  ALL TESTS PASSED!" -ForegroundColor Green
} else {
    Write-Host "  SOME TESTS FAILED" -ForegroundColor Red
}
Write-Host "========================================`n" -ForegroundColor Cyan
