# 文档协作模块测试脚本

Write-Host "=== 文档协作模块测试 ===" -ForegroundColor Cyan

# 1. 登录获取token
Write-Host "`n1. 测试登录..." -ForegroundColor Yellow
$loginResponse = Invoke-RestMethod -Uri "http://localhost:8080/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$token = $loginResponse.data.token
Write-Host "✓ 登录成功，获取token" -ForegroundColor Green

$headers = @{
    "Authorization" = "Bearer $token"
    "Content-Type" = "application/json"
}

# 2. 获取文档列表
Write-Host "`n2. 获取文档列表..." -ForegroundColor Yellow
$documents = Invoke-RestMethod -Uri "http://localhost:8080/document/list" -Headers $headers
Write-Host "✓ 文档数量: $($documents.data.Count)" -ForegroundColor Green

if ($documents.data.Count -gt 0) {
    $docId = $documents.data[0].id
    Write-Host "  测试文档ID: $docId" -ForegroundColor Gray
    
    # 3. 获取文档详情
    Write-Host "`n3. 获取文档详情..." -ForegroundColor Yellow
    $doc = Invoke-RestMethod -Uri "http://localhost:8080/document/$docId" -Headers $headers
    Write-Host "✓ 文档标题: $($doc.data.title)" -ForegroundColor Green
    Write-Host "  - 版本: $($doc.data.version)" -ForegroundColor Gray
    Write-Host "  - 类型: $($doc.data.type)" -ForegroundColor Gray
    
    # 4. 获取版本历史
    Write-Host "`n4. 获取版本历史..." -ForegroundColor Yellow
    $versions = Invoke-RestMethod -Uri "http://localhost:8080/document/version/list/$docId" -Headers $headers
    Write-Host "✓ 版本数量: $($versions.data.Count)" -ForegroundColor Green
    
    if ($versions.data.Count -gt 0) {
        Write-Host "  - 最新版本: $($versions.data[0].version)" -ForegroundColor Gray
        Write-Host "  - 编辑者: $($versions.data[0].editorName)" -ForegroundColor Gray
    }
    
    # 5. 添加评论
    Write-Host "`n5. 添加评论..." -ForegroundColor Yellow
    $comment = @{
        documentId = $docId
        content = "这是一条测试评论-$(Get-Date -Format 'yyyyMMddHHmmss')"
    } | ConvertTo-Json
    
    Invoke-RestMethod -Uri "http://localhost:8080/document/comment" -Method POST -Headers $headers -Body $comment | Out-Null
    Write-Host "✓ 评论添加成功" -ForegroundColor Green
    
    # 6. 获取评论列表
    Write-Host "`n6. 获取评论列表..." -ForegroundColor Yellow
    $comments = Invoke-RestMethod -Uri "http://localhost:8080/document/comment/list/$docId" -Headers $headers
    Write-Host "✓ 评论数量: $($comments.data.Count)" -ForegroundColor Green
    
    # 7. 检查权限
    Write-Host "`n7. 检查文档权限..." -ForegroundColor Yellow
    $permission = Invoke-RestMethod -Uri "http://localhost:8080/document/permission/check?documentId=$docId" -Headers $headers
    Write-Host "✓ 查看权限: $($permission.data.canView)" -ForegroundColor Green
    Write-Host "✓ 编辑权限: $($permission.data.canEdit)" -ForegroundColor Green
    
    # 8. 获取权限列表
    Write-Host "`n8. 获取权限列表..." -ForegroundColor Yellow
    $perms = Invoke-RestMethod -Uri "http://localhost:8080/document/permission/list/$docId" -Headers $headers
    Write-Host "✓ 授权用户数: $($perms.data.Count)" -ForegroundColor Green
}

# 9. 测试文件上传
Write-Host "`n9. 测试文件上传..." -ForegroundColor Yellow
$testFile = "$env:TEMP\test-document.txt"
"这是一个测试文件内容-$(Get-Date)" | Out-File -FilePath $testFile -Encoding UTF8

$uploadHeaders = @{
    "Authorization" = "Bearer $token"
}

try {
    $uploadResult = Invoke-RestMethod -Uri "http://localhost:8080/document/upload" -Method POST -Headers $uploadHeaders -Form @{
        file = Get-Item $testFile
    }
    Write-Host "✓ 文件上传成功" -ForegroundColor Green
    Write-Host "  - 文件URL: $($uploadResult.data.fileUrl)" -ForegroundColor Gray
    Write-Host "  - 文件大小: $($uploadResult.data.fileSize) bytes" -ForegroundColor Gray
} catch {
    Write-Host "✗ 文件上传失败: $_" -ForegroundColor Red
}

# 清理测试文件
Remove-Item $testFile -ErrorAction SilentlyContinue

Write-Host "`n=== 测试完成 ===" -ForegroundColor Cyan
