# 测试文档最近活动API
$baseUrl = "http://localhost:8080"

# 1. 登录获取token
Write-Host "`n=== 1. 登录获取token ===" -ForegroundColor Cyan
$loginResponse = Invoke-RestMethod -Uri "$baseUrl/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"admin123"}'
$token = $loginResponse.data.token
Write-Host "Token获取成功: $($token.Substring(0, 20))..." -ForegroundColor Green

$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}

# 2. 获取文档列表
Write-Host "`n=== 2. 获取文档列表 ===" -ForegroundColor Cyan
$docs = Invoke-RestMethod -Uri "$baseUrl/document/list" -Method GET -Headers $headers
Write-Host "文档数量: $($docs.data.Count)" -ForegroundColor Green

if ($docs.data.Count -gt 0) {
    $docId = $docs.data[0].id
    Write-Host "测试文档ID: $docId" -ForegroundColor Yellow
    Write-Host "文档标题: $($docs.data[0].title)" -ForegroundColor Yellow

    # 3. 测试最近活动API
    Write-Host "`n=== 3. 获取文档最近活动 ===" -ForegroundColor Cyan
    try {
        $activities = Invoke-RestMethod -Uri "$baseUrl/document/activity/recent/$docId" -Method GET -Headers $headers
        Write-Host "活动数量: $($activities.data.Count)" -ForegroundColor Green
        
        if ($activities.data.Count -gt 0) {
            Write-Host "`n最近活动列表:" -ForegroundColor Cyan
            foreach ($activity in $activities.data) {
                Write-Host "  - [$($activity.type)] $($activity.user) $($activity.action) at $($activity.time)" -ForegroundColor White
            }
        } else {
            Write-Host "暂无活动记录（这是正常的，如果文档没有编辑历史或评论）" -ForegroundColor Yellow
        }
    } catch {
        Write-Host "错误: $_" -ForegroundColor Red
        Write-Host "响应: $_.Exception.Response" -ForegroundColor Red
    }
} else {
    Write-Host "没有文档可供测试" -ForegroundColor Yellow
}

Write-Host "`n=== 测试完成 ===" -ForegroundColor Cyan
