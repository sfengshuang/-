$token = (Invoke-RestMethod -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"admin123"}').data.token
Write-Host "Token: $token"

$headers = @{
    "Authorization" = "Bearer $token"
}

try {
    $result = Invoke-RestMethod -Uri "http://localhost:8080/document/activity/recent/1" -Method GET -Headers $headers
    Write-Host "Success: $($result | ConvertTo-Json -Depth 5)"
} catch {
    Write-Host "Error: $_"
    Write-Host "Status: $($_.Exception.Response.StatusCode)"
    Write-Host "Response: $($_.ErrorDetails.Message)"
}
