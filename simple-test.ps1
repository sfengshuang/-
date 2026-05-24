$baseUrl = "http://localhost:8080"

Write-Host "`n=== Test 1: Login ===" -ForegroundColor Cyan
$loginResponse = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$token = $loginResponse.data.token
Write-Host "Token: OK" -ForegroundColor Green

$headers = @{
    "Authorization" = "Bearer $token"
}

Write-Host "`n=== Test 2: Get Users ===" -ForegroundColor Cyan
$response = Invoke-WebRequest -Uri "http://localhost:8080/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
$data = ($response.Content | ConvertFrom-Json).data
Write-Host "Users: $($data.records.Count)" -ForegroundColor Green

Write-Host "`n=== Test 3: Update User ===" -ForegroundColor Cyan
$user = $data.records | Where-Object { $_.username -ne "admin" } | Select-Object -First 1
if ($user) {
    Write-Host "Updating user: $($user.username)" -ForegroundColor Yellow
    $body = @{
        id = $user.id
        realName = "Updated Name"
        email = "updated@example.com"
    } | ConvertTo-Json
    
    $response = Invoke-WebRequest -Uri "$baseUrl/system/user" -Method PUT -Headers $headers -Body $body -UseBasicParsing
    $result = $response.Content | ConvertFrom-Json
    if ($result.code -eq 0) {
        Write-Host "SUCCESS" -ForegroundColor Green
    } else {
        Write-Host "FAILED: $($result.message)" -ForegroundColor Red
    }
} else {
    Write-Host "No user to update" -ForegroundColor Yellow
}

Write-Host "`n=== Test 4: Get Pending Projects ===" -ForegroundColor Cyan
$response = Invoke-WebRequest -Uri "$baseUrl/system/project/pending" -Headers $headers -UseBasicParsing
$data = $response.Content | ConvertFrom-Json
Write-Host "Pending projects: $($data.data.Count)" -ForegroundColor Green

Write-Host "`n=== All Tests Complete ===" -ForegroundColor Cyan
