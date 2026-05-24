$token = ((Invoke-WebRequest -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}' -UseBasicParsing).Content | ConvertFrom-Json).data.token
$headers = @{Authorization="Bearer $token"; "Content-Type"="application/json"}

Write-Host "`n=== 测试用户更新 ===" -ForegroundColor Cyan

# 获取用户
$response = Invoke-WebRequest -Uri "http://localhost:8080/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
$users = ($response.Content | ConvertFrom-Json).data.records
$user = $users | Where-Object { $_.username -ne "admin" } | Select-Object -First 1

if ($user) {
    Write-Host "更新用户: $($user.username) (ID: $($user.id))" -ForegroundColor Yellow
    Write-Host "更新前姓名: $($user.realName)" -ForegroundColor Gray
    
    # 更新用户
    $body = @{
        id = $user.id
        realName = "测试姓名_$(Get-Date -Format 'HHmmss')"
    } | ConvertTo-Json
    
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:8080/system/user" -Method PUT -Headers $headers -Body $body -UseBasicParsing
        $result = $response.Content | ConvertFrom-Json
        
        if ($result.code -eq 0) {
            Write-Host "✓ 更新成功!" -ForegroundColor Green
            
            # 验证更新
            $response = Invoke-WebRequest -Uri "http://localhost:8080/system/user/page?current=1&size=10" -Headers $headers -UseBasicParsing
            $users = ($response.Content | ConvertFrom-Json).data.records
            $updatedUser = $users | Where-Object { $_.id -eq $user.id } | Select-Object -First 1
            Write-Host "更新后姓名: $($updatedUser.realName)" -ForegroundColor Green
        } else {
            Write-Host "✗ 更新失败: $($result.message)" -ForegroundColor Red
        }
    } catch {
        Write-Host "✗ 请求失败: $_" -ForegroundColor Red
        Write-Host "响应: $($_.ErrorDetails.Message)" -ForegroundColor Red
    }
} else {
    Write-Host "没有找到可测试的用户" -ForegroundColor Yellow
}
