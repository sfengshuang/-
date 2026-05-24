$baseUrl = "http://localhost:8080"

Write-Host "=== Login ===" 
$loginResponse = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"admin123"}'
$token = $loginResponse.data.token
Write-Host "Token: OK"

$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}

Write-Host "`n=== Get Documents ===" 
$docs = Invoke-RestMethod -Uri "$baseUrl/document/list" -Method GET -Headers $headers
Write-Host "Documents: $($docs.data.Count)"

if ($docs.data.Count -gt 0) {
    $docId = $docs.data[0].id
    Write-Host "Doc ID: $docId"
    
    Write-Host "`n=== Get Recent Activities ===" 
    $activities = Invoke-RestMethod -Uri "$baseUrl/document/activity/recent/$docId" -Method GET -Headers $headers
    Write-Host "Activities: $($activities.data.Count)"
    
    if ($activities.data.Count -gt 0) {
        foreach ($activity in $activities.data) {
            Write-Host "  [$($activity.type)] $($activity.user) - $($activity.action)"
        }
    }
}

Write-Host "`n=== Test Complete ==="
