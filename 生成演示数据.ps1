# 高校科研项目管理系统 - 演示数据生成脚本
# 用于生成答辩演示所需的完整测试数据

$BASE_URL = "http://localhost:8080"
$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "演示数据生成脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. 登录admin账号获取token
Write-Host "`n[1/8] 登录admin账号..." -ForegroundColor Yellow
$adminLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$adminToken = $adminLogin.data.token
$adminHeaders = @{'Authorization'="Bearer $adminToken"; 'Content-Type'='application/json'}
Write-Host "✓ admin登录成功" -ForegroundColor Green

# 2. 创建测试用户（如果不存在）
Write-Host "`n[2/8] 创建测试用户..." -ForegroundColor Yellow

# 用户1：项目负责人
$leaderUser = @{
    username = "demo_leader"
    password = "123456"
    realName = "张教授"
    role = "leader"
    email = "zhang@university.edu.cn"
    phone = "13800138001"
    department = "计算机科学与技术学院"
} | ConvertTo-Json

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $leaderUser
    Write-Host "✓ 创建项目负责人：demo_leader / 123456" -ForegroundColor Green
} catch {
    Write-Host "⚠ 项目负责人可能已存在" -ForegroundColor Yellow
}

# 用户2：核心成员
$coreUser = @{
    username = "demo_core"
    password = "123456"
    realName = "李博士"
    role = "core"
    email = "li@university.edu.cn"
    phone = "13800138002"
    department = "计算机科学与技术学院"
} | ConvertTo-Json

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $coreUser
    Write-Host "✓ 创建核心成员：demo_core / 123456" -ForegroundColor Green
} catch {
    Write-Host "⚠ 核心成员可能已存在" -ForegroundColor Yellow
}

# 用户3：普通成员
$memberUser = @{
    username = "demo_member"
    password = "123456"
    realName = "王同学"
    role = "member"
    email = "wang@university.edu.cn"
    phone = "13800138003"
    department = "计算机科学与技术学院"
    studentId = "2024001"
} | ConvertTo-Json

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $memberUser
    Write-Host "✓ 创建普通成员：demo_member / 123456" -ForegroundColor Green
} catch {
    Write-Host "⚠ 普通成员可能已存在" -ForegroundColor Yellow
}

# 用户4：另一个普通成员
$member2User = @{
    username = "demo_member2"
    password = "123456"
    realName = "刘同学"
    role = "member"
    email = "liu@university.edu.cn"
    phone = "13800138004"
    department = "计算机科学与技术学院"
    studentId = "2024002"
} | ConvertTo-Json

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $member2User
    Write-Host "✓ 创建普通成员：demo_member2 / 123456" -ForegroundColor Green
} catch {
    Write-Host "⚠ 普通成员2可能已存在" -ForegroundColor Yellow
}

# 3. 创建团队
Write-Host "`n[3/8] 创建演示团队..." -ForegroundColor Yellow

$team = @{
    name = "人工智能科研团队"
    description = "专注于深度学习、计算机视觉和自然语言处理研究"
    researchDirection = "人工智能与机器学习"
} | ConvertTo-Json

$teamResult = Invoke-RestMethod -Uri "$BASE_URL/team" -Method POST -Headers $adminHeaders -Body $team
$teamId = $teamResult.data.id
Write-Host "✓ 创建团队成功，团队ID: $teamId" -ForegroundColor Green

# 4. 创建项目（自动关联团队）
Write-Host "`n[4/8] 创建演示项目..." -ForegroundColor Yellow

# 项目1：在研项目
$project1 = @{
    name = "基于深度学习的图像识别研究"
    source = "国家自然科学基金"
    description = "研究基于卷积神经网络的图像识别算法，提高识别准确率和效率"
    totalFunding = 500000
    startDate = "2026-01-01"
    endDate = "2026-12-31"
    stage = "实施"
    status = 1
} | ConvertTo-Json

$project1Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project1
$project1Id = $project1Result.data.id
Write-Host "✓ 创建项目1成功，项目ID: $project1Id" -ForegroundColor Green

# 项目2：立项阶段
$project2 = @{
    name = "自然语言处理在医疗诊断中的应用"
    source = "省部级科研项目"
    description = "利用NLP技术分析医疗病历，辅助医生进行疾病诊断"
    totalFunding = 300000
    startDate = "2026-03-01"
    endDate = "2027-02-28"
    stage = "立项"
    status = 0
} | ConvertTo-Json

$project2Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project2
$project2Id = $project2Result.data.id
Write-Host "✓ 创建项目2成功，项目ID: $project2Id" -ForegroundColor Green

# 项目3：结题阶段
$project3 = @{
    name = "智能推荐系统关键技术研究"
    source = "校企合作项目"
    description = "研究基于协同过滤和深度学习的智能推荐算法"
    totalFunding = 200000
    startDate = "2025-01-01"
    endDate = "2025-12-31"
    stage = "结题"
    status = 1
    progress = 100
} | ConvertTo-Json

$project3Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project3
$project3Id = $project3Result.data.id
Write-Host "✓ 创建项目3成功，项目ID: $project3Id" -ForegroundColor Green

# 5. 为项目1创建任务
Write-Host "`n[5/8] 创建项目任务..." -ForegroundColor Yellow

# 获取用户ID
$users = (Invoke-RestMethod -Uri "$BASE_URL/system/user/list" -Method GET -Headers $adminHeaders).data
$leaderId = ($users | Where-Object { $_.username -eq "demo_leader" }).id
$coreId = ($users | Where-Object { $_.username -eq "demo_core" }).id
$memberId = ($users | Where-Object { $_.username -eq "demo_member" }).id
$member2Id = ($users | Where-Object { $_.username -eq "demo_member2" }).id

Write-Host "  用户ID - leader: $leaderId, core: $coreId, member: $memberId, member2: $member2Id" -ForegroundColor Gray

# 任务1：数据收集（已完成）
$task1 = @{
    projectId = $project1Id
    title = "数据收集与预处理"
    description = "收集10000张图像数据并进行标注和预处理"
    assigneeId = $memberId
    priority = 2
    status = 2
    progress = 100
    startDate = "2026-01-01"
    dueDate = "2026-03-31"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task1 | Out-Null
Write-Host "✓ 创建任务1：数据收集与预处理（已完成 100%）" -ForegroundColor Green

# 任务2：模型训练（进行中）
$task2 = @{
    projectId = $project1Id
    title = "模型训练与优化"
    description = "使用ResNet50进行模型训练，优化超参数"
    assigneeId = $coreId
    priority = 1
    status = 1
    progress = 60
    startDate = "2026-04-01"
    dueDate = "2026-06-30"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task2 | Out-Null
Write-Host "✓ 创建任务2：模型训练与优化（进行中 60%）" -ForegroundColor Green

# 任务3：实验分析（进行中）
$task3 = @{
    projectId = $project1Id
    title = "实验结果分析"
    description = "分析模型准确率和性能指标，生成实验报告"
    assigneeId = $member2Id
    priority = 2
    status = 1
    progress = 30
    startDate = "2026-07-01"
    dueDate = "2026-09-30"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task3 | Out-Null
Write-Host "✓ 创建任务3：实验结果分析（进行中 30%）" -ForegroundColor Green

# 任务4：论文撰写（未开始）
$task4 = @{
    projectId = $project1Id
    title = "论文撰写与投稿"
    description = "撰写学术论文并投稿到CCF-A类会议"
    assigneeId = $leaderId
    priority = 1
    status = 0
    progress = 0
    startDate = "2026-10-01"
    dueDate = "2026-12-31"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task4 | Out-Null
Write-Host "✓ 创建任务4：论文撰写与投稿（未开始 0%）" -ForegroundColor Green

# 6. 创建经费记录
Write-Host "`n[6/8] 创建经费记录..." -ForegroundColor Yellow

# 经费1：设备费（已复核）
$funding1 = @{
    projectId = $project1Id
    amount = 50000
    category = "设备费"
    purpose = "购买GPU服务器用于模型训练"
    status = 2
    applyTime = "2026-02-01"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/funding" -Method POST -Headers $adminHeaders -Body $funding1 | Out-Null
Write-Host "✓ 创建经费1：设备费 50000元（已复核）" -ForegroundColor Green

# 经费2：差旅费（主持人已通过）
$funding2 = @{
    projectId = $project1Id
    amount = 8000
    category = "差旅费"
    purpose = "参加CVPR 2026学术会议"
    status = 1
    applyTime = "2026-03-15"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/funding" -Method POST -Headers $adminHeaders -Body $funding2 | Out-Null
Write-Host "✓ 创建经费2：差旅费 8000元（主持人已通过）" -ForegroundColor Green

# 经费3：会议费（待审核）
$funding3 = @{
    projectId = $project1Id
    amount = 5000
    category = "会议费"
    purpose = "举办学术研讨会"
    status = 0
    applyTime = "2026-04-01"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/funding" -Method POST -Headers $adminHeaders -Body $funding3 | Out-Null
Write-Host "✓ 创建经费3：会议费 5000元（待审核）" -ForegroundColor Green

# 经费4：材料费（已拒绝）
$funding4 = @{
    projectId = $project1Id
    amount = 3000
    category = "材料费"
    purpose = "购买办公用品"
    status = 3
    applyTime = "2026-01-20"
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/funding" -Method POST -Headers $adminHeaders -Body $funding4 | Out-Null
Write-Host "✓ 创建经费4：材料费 3000元（已拒绝）" -ForegroundColor Green

# 7. 创建科研成果
Write-Host "`n[7/8] 创建科研成果..." -ForegroundColor Yellow

# 成果1：论文
$achievement1 = @{
    projectId = $project1Id
    type = "论文"
    title = "基于深度学习的图像识别方法研究"
    authors = "张教授, 李博士, 王同学"
    journal = "计算机学报"
    publishDate = "2026-06-15"
    status = 1
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement1 | Out-Null
Write-Host "✓ 创建成果1：论文《基于深度学习的图像识别方法研究》" -ForegroundColor Green

# 成果2：专利
$achievement2 = @{
    projectId = $project1Id
    type = "专利"
    title = "一种基于卷积神经网络的图像分类方法"
    authors = "张教授, 李博士"
    patentNumber = "CN202610001"
    publishDate = "2026-05-20"
    status = 1
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement2 | Out-Null
Write-Host "✓ 创建成果2：专利《一种基于卷积神经网络的图像分类方法》" -ForegroundColor Green

# 成果3：软著
$achievement3 = @{
    projectId = $project1Id
    type = "软著"
    title = "智能图像识别系统V1.0"
    authors = "张教授, 王同学, 刘同学"
    registerNumber = "2026SR001"
    publishDate = "2026-07-10"
    status = 1
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement3 | Out-Null
Write-Host "✓ 创建成果3：软著《智能图像识别系统V1.0》" -ForegroundColor Green

# 8. 创建文档
Write-Host "`n[8/8] 创建文档..." -ForegroundColor Yellow

$doc1 = @{
    projectId = $project1Id
    title = "项目开题报告"
    content = "# 项目开题报告\n\n## 研究背景\n随着深度学习技术的发展..."
    type = "报告"
    status = 1
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/document" -Method POST -Headers $adminHeaders -Body $doc1 | Out-Null
Write-Host "✓ 创建文档1：项目开题报告" -ForegroundColor Green

$doc2 = @{
    projectId = $project1Id
    title = "实验数据记录"
    content = "# 实验数据记录\n\n## 实验1\n- 准确率：95.2%\n- 损失值：0.05..."
    type = "实验数据"
    status = 1
} | ConvertTo-Json

Invoke-RestMethod -Uri "$BASE_URL/document" -Method POST -Headers $adminHeaders -Body $doc2 | Out-Null
Write-Host "✓ 创建文档2：实验数据记录" -ForegroundColor Green

# 汇总信息
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "演示数据生成完成！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan

Write-Host "`n📋 演示账号信息：" -ForegroundColor Yellow
Write-Host "  管理员：admin / 123456" -ForegroundColor White
Write-Host "  项目负责人：demo_leader / 123456" -ForegroundColor White
Write-Host "  核心成员：demo_core / 123456" -ForegroundColor White
Write-Host "  普通成员：demo_member / 123456" -ForegroundColor White
Write-Host "  普通成员2：demo_member2 / 123456" -ForegroundColor White

Write-Host "`n📊 演示数据汇总：" -ForegroundColor Yellow
Write-Host "  团队：1个（人工智能科研团队）" -ForegroundColor White
Write-Host "  项目：3个（实施阶段、立项阶段、结题阶段）" -ForegroundColor White
Write-Host "  任务：4个（已完成1个、进行中2个、未开始1个）" -ForegroundColor White
Write-Host "  经费：4笔（已复核1笔、主持人已通过1笔、待审核1笔、已拒绝1笔）" -ForegroundColor White
Write-Host "  成果：3个（论文1篇、专利1项、软著1项）" -ForegroundColor White
Write-Host "  文档：2个（开题报告、实验数据）" -ForegroundColor White

Write-Host "`n🎯 演示建议流程：" -ForegroundColor Yellow
Write-Host "  1. 使用 admin 登录，展示系统管理功能" -ForegroundColor White
Write-Host "  2. 使用 demo_leader 登录，展示项目管理和经费审核" -ForegroundColor White
Write-Host "  3. 使用 demo_member 登录，展示任务进度更新" -ForegroundColor White
Write-Host "  4. 使用 demo_core 登录，展示核心成员权限" -ForegroundColor White

Write-Host "`n✨ 祝您答辩顺利！" -ForegroundColor Green
