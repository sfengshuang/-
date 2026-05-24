# Demo Data Generation Script for Research Management System
# This script generates complete demo data for presentation

$BASE_URL = "http://localhost:8080"
$ErrorActionPreference = "Stop"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Demo Data Generation Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. Login as admin
Write-Host "`n[1/8] Login as admin..." -ForegroundColor Yellow
$adminLogin = Invoke-RestMethod -Uri "$BASE_URL/auth/login" -Method POST -ContentType "application/json" -Body '{"username":"admin","password":"123456"}'
$adminToken = $adminLogin.data.token
$adminHeaders = @{'Authorization'="Bearer $adminToken"; 'Content-Type'='application/json'}
Write-Host "OK: Admin login success" -ForegroundColor Green

# 2. Create test users
Write-Host "`n[2/8] Create test users..." -ForegroundColor Yellow

# User 1: Project Leader
$leaderUser = @{}
$leaderUser.username = "demo_leader"
$leaderUser.password = "123456"
$leaderUser.realName = "Prof. Zhang"
$leaderUser.role = "leader"
$leaderUser.email = "zhang@university.edu.cn"
$leaderUser.phone = "13800138001"
$leaderUser.department = "Computer Science"
$leaderJson = $leaderUser | ConvertTo-Json -Compress

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $leaderJson
    Write-Host "OK: Created demo_leader / 123456" -ForegroundColor Green
} catch {
    Write-Host "WARN: demo_leader may already exist" -ForegroundColor Yellow
}

# User 2: Core Member
$coreUser = @{}
$coreUser.username = "demo_core"
$coreUser.password = "123456"
$coreUser.realName = "Dr. Li"
$coreUser.role = "core"
$coreUser.email = "li@university.edu.cn"
$coreUser.phone = "13800138002"
$coreUser.department = "Computer Science"
$coreJson = $coreUser | ConvertTo-Json -Compress

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $coreJson
    Write-Host "OK: Created demo_core / 123456" -ForegroundColor Green
} catch {
    Write-Host "WARN: demo_core may already exist" -ForegroundColor Yellow
}

# User 3: Member
$memberUser = @{}
$memberUser.username = "demo_member"
$memberUser.password = "123456"
$memberUser.realName = "Student Wang"
$memberUser.role = "member"
$memberUser.email = "wang@university.edu.cn"
$memberUser.phone = "13800138003"
$memberUser.department = "Computer Science"
$memberUser.studentId = "2024001"
$memberJson = $memberUser | ConvertTo-Json -Compress

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $memberJson
    Write-Host "OK: Created demo_member / 123456" -ForegroundColor Green
} catch {
    Write-Host "WARN: demo_member may already exist" -ForegroundColor Yellow
}

# User 4: Member 2
$member2User = @{}
$member2User.username = "demo_member2"
$member2User.password = "123456"
$member2User.realName = "Student Liu"
$member2User.role = "member"
$member2User.email = "liu@university.edu.cn"
$member2User.phone = "13800138004"
$member2User.department = "Computer Science"
$member2User.studentId = "2024002"
$member2Json = $member2User | ConvertTo-Json -Compress

try {
    $result = Invoke-RestMethod -Uri "$BASE_URL/system/user" -Method POST -Headers $adminHeaders -Body $member2Json
    Write-Host "OK: Created demo_member2 / 123456" -ForegroundColor Green
} catch {
    Write-Host "WARN: demo_member2 may already exist" -ForegroundColor Yellow
}

# 3. Get user IDs
Write-Host "`n[3/8] Get user IDs..." -ForegroundColor Yellow
$users = (Invoke-RestMethod -Uri "$BASE_URL/system/user/list" -Method GET -Headers $adminHeaders).data
$leaderId = ($users | Where-Object { $_.username -eq "demo_leader" }).id
$coreId = ($users | Where-Object { $_.username -eq "demo_core" }).id
$memberId = ($users | Where-Object { $_.username -eq "demo_member" }).id
$member2Id = ($users | Where-Object { $_.username -eq "demo_member2" }).id

Write-Host "  User IDs - leader: $leaderId, core: $coreId, member: $memberId, member2: $member2Id" -ForegroundColor Gray

# 4. Create Team
Write-Host "`n[4/8] Create demo team..." -ForegroundColor Yellow

$team = @{}
$team.name = "AI Research Team"
$team.description = "Focus on deep learning, computer vision and NLP research"
$team.leaderId = $leaderId
$team.memberCount = 4
$team.status = 1
$teamJson = $team | ConvertTo-Json -Compress

$teamResult = Invoke-RestMethod -Uri "$BASE_URL/team" -Method POST -Headers $adminHeaders -Body $teamJson
$teamId = $teamResult.data.id
Write-Host "OK: Created team, ID: $teamId" -ForegroundColor Green

# 5. Create Projects
Write-Host "`n[5/8] Create demo projects..." -ForegroundColor Yellow

# Project 1: In Progress
$project1 = @{}
$project1.name = "Deep Learning Based Image Recognition"
$project1.source = "National Natural Science Foundation"
$project1.description = "Research on CNN-based image recognition algorithms"
$project1.totalFunding = 500000
$project1.startDate = "2026-01-01"
$project1.endDate = "2026-12-31"
$project1.stage = "Implementation"
$project1.status = 1
$project1Json = $project1 | ConvertTo-Json -Compress

$project1Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project1Json
$project1Id = $project1Result.data.id
Write-Host "OK: Created project 1 (Implementation), ID: $project1Id" -ForegroundColor Green

# Project 2: Initiation
$project2 = @{}
$project2.name = "NLP in Medical Diagnosis"
$project2.source = "Provincial Research Project"
$project2.description = "Use NLP to analyze medical records for diagnosis assistance"
$project2.totalFunding = 300000
$project2.startDate = "2026-03-01"
$project2.endDate = "2027-02-28"
$project2.stage = "Initiation"
$project2.status = 0
$project2Json = $project2 | ConvertTo-Json -Compress

$project2Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project2Json
$project2Id = $project2Result.data.id
Write-Host "OK: Created project 2 (Initiation), ID: $project2Id" -ForegroundColor Green

# Project 3: Completed
$project3 = @{}
$project3.name = "Intelligent Recommendation System"
$project3.source = "Industry-University Cooperation"
$project3.description = "Research on collaborative filtering and deep learning recommendation"
$project3.totalFunding = 200000
$project3.startDate = "2025-01-01"
$project3.endDate = "2025-12-31"
$project3.stage = "Completed"
$project3.status = 1
$project3.progress = 100
$project3Json = $project3 | ConvertTo-Json -Compress

$project3Result = Invoke-RestMethod -Uri "$BASE_URL/project" -Method POST -Headers $adminHeaders -Body $project3Json
$project3Id = $project3Result.data.id
Write-Host "OK: Created project 3 (Completed), ID: $project3Id" -ForegroundColor Green

# 6. Create Tasks for Project 1
Write-Host "`n[6/8] Create project tasks..." -ForegroundColor Yellow

# Task 1: Data Collection (Completed)
$task1 = @{}
$task1.projectId = $project1Id
$task1.title = "Data Collection and Preprocessing"
$task1.description = "Collect 10000 images and annotate"
$task1.assigneeId = $memberId
$task1.priority = 2
$task1.status = 2
$task1.progress = 100
$task1.startDate = "2026-01-01"
$task1.dueDate = "2026-03-31"
$task1Json = $task1 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task1Json | Out-Null
Write-Host "OK: Task 1 - Data Collection (Completed 100%)" -ForegroundColor Green

# Task 2: Model Training (In Progress)
$task2 = @{}
$task2.projectId = $project1Id
$task2.title = "Model Training and Optimization"
$task2.description = "Train model using ResNet50"
$task2.assigneeId = $coreId
$task2.priority = 1
$task2.status = 1
$task2.progress = 60
$task2.startDate = "2026-04-01"
$task2.dueDate = "2026-06-30"
$task2Json = $task2 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task2Json | Out-Null
Write-Host "OK: Task 2 - Model Training (In Progress 60%)" -ForegroundColor Green

# Task 3: Experiment Analysis (In Progress)
$task3 = @{}
$task3.projectId = $project1Id
$task3.title = "Experiment Results Analysis"
$task3.description = "Analyze model accuracy and performance"
$task3.assigneeId = $member2Id
$task3.priority = 2
$task3.status = 1
$task3.progress = 30
$task3.startDate = "2026-07-01"
$task3.dueDate = "2026-09-30"
$task3Json = $task3 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task3Json | Out-Null
Write-Host "OK: Task 3 - Experiment Analysis (In Progress 30%)" -ForegroundColor Green

# Task 4: Paper Writing (Not Started)
$task4 = @{}
$task4.projectId = $project1Id
$task4.title = "Paper Writing and Submission"
$task4.description = "Write academic paper for CCF-A conference"
$task4.assigneeId = $leaderId
$task4.priority = 1
$task4.status = 0
$task4.progress = 0
$task4.startDate = "2026-10-01"
$task4.dueDate = "2026-12-31"
$task4Json = $task4 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/project/task" -Method POST -Headers $adminHeaders -Body $task4Json | Out-Null
Write-Host "OK: Task 4 - Paper Writing (Not Started 0%)" -ForegroundColor Green

# 7. Create Funding Records
Write-Host "`n[7/8] Create funding records..." -ForegroundColor Yellow

# Funding 1: Equipment (Approved)
$funding1 = @{}
$funding1.projectId = $project1Id
$funding1.amount = 50000
$funding1.category = "Equipment"
$funding1.purpose = "GPU server for model training"
$funding1.status = 2
$funding1.applyTime = "2026-02-01"
$funding1Json = $funding1 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/funding/expense" -Method POST -Headers $adminHeaders -Body $funding1Json | Out-Null
Write-Host "OK: Funding 1 - Equipment 50000 (Admin Approved)" -ForegroundColor Green

# Funding 2: Travel (Host Approved)
$funding2 = @{}
$funding2.projectId = $project1Id
$funding2.amount = 8000
$funding2.category = "Travel"
$funding2.purpose = "Attend CVPR 2026 conference"
$funding2.status = 1
$funding2.applyTime = "2026-03-15"
$funding2Json = $funding2 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/funding/expense" -Method POST -Headers $adminHeaders -Body $funding2Json | Out-Null
Write-Host "OK: Funding 2 - Travel 8000 (Host Approved)" -ForegroundColor Green

# Funding 3: Conference (Pending)
$funding3 = @{}
$funding3.projectId = $project1Id
$funding3.amount = 5000
$funding3.category = "Conference"
$funding3.purpose = "Academic seminar"
$funding3.status = 0
$funding3.applyTime = "2026-04-01"
$funding3Json = $funding3 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/funding/expense" -Method POST -Headers $adminHeaders -Body $funding3Json | Out-Null
Write-Host "OK: Funding 3 - Conference 5000 (Pending)" -ForegroundColor Green

# Funding 4: Material (Rejected)
$funding4 = @{}
$funding4.projectId = $project1Id
$funding4.amount = 3000
$funding4.category = "Material"
$funding4.purpose = "Office supplies"
$funding4.status = 3
$funding4.applyTime = "2026-01-20"
$funding4Json = $funding4 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/funding/expense" -Method POST -Headers $adminHeaders -Body $funding4Json | Out-Null
Write-Host "OK: Funding 4 - Material 3000 (Rejected)" -ForegroundColor Green

# 8. Create Achievements
Write-Host "`n[8/8] Create achievements..." -ForegroundColor Yellow

# Achievement 1: Paper
$achievement1 = @{}
$achievement1.projectId = $project1Id
$achievement1.type = "论文"
$achievement1.title = "Research on Deep Learning Based Image Recognition"
$achievement1.authors = "Prof. Zhang, Dr. Li, Student Wang"
$achievement1.journal = "Chinese Journal of Computers"
$achievement1.publishDate = "2026-06-15"
$achievement1.status = 1
$achievement1Json = $achievement1 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement1Json | Out-Null
Write-Host "OK: Achievement 1 - Paper" -ForegroundColor Green

# Achievement 2: Patent
$achievement2 = @{}
$achievement2.projectId = $project1Id
$achievement2.type = "专利"
$achievement2.title = "Image Classification Method Based on CNN"
$achievement2.authors = "Prof. Zhang, Dr. Li"
$achievement2.patentNumber = "CN202610001"
$achievement2.publishDate = "2026-05-20"
$achievement2.status = 1
$achievement2Json = $achievement2 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement2Json | Out-Null
Write-Host "OK: Achievement 2 - Patent" -ForegroundColor Green

# Achievement 3: Software Copyright
$achievement3 = @{}
$achievement3.projectId = $project1Id
$achievement3.type = "软著"
$achievement3.title = "Intelligent Image Recognition System V1.0"
$achievement3.authors = "Prof. Zhang, Student Wang, Student Liu"
$achievement3.registerNumber = "2026SR001"
$achievement3.publishDate = "2026-07-10"
$achievement3.status = 1
$achievement3Json = $achievement3 | ConvertTo-Json -Compress

Invoke-RestMethod -Uri "$BASE_URL/achievement" -Method POST -Headers $adminHeaders -Body $achievement3Json | Out-Null
Write-Host "OK: Achievement 3 - Software Copyright" -ForegroundColor Green

# Summary
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Demo Data Generation Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan

Write-Host "`nDemo Accounts:" -ForegroundColor Yellow
Write-Host "  Admin: admin / 123456" -ForegroundColor White
Write-Host "  Leader: demo_leader / 123456" -ForegroundColor White
Write-Host "  Core: demo_core / 123456" -ForegroundColor White
Write-Host "  Member: demo_member / 123456" -ForegroundColor White
Write-Host "  Member2: demo_member2 / 123456" -ForegroundColor White

Write-Host "`nData Summary:" -ForegroundColor Yellow
Write-Host "  Teams: 1 (AI Research Team)" -ForegroundColor White
Write-Host "  Projects: 3 (Implementation, Initiation, Completed)" -ForegroundColor White
Write-Host "  Tasks: 4 (1 Completed, 2 In Progress, 1 Not Started)" -ForegroundColor White
Write-Host "  Funding: 4 (1 Admin Approved, 1 Host Approved, 1 Pending, 1 Rejected)" -ForegroundColor White
Write-Host "  Achievements: 3 (1 Paper, 1 Patent, 1 Copyright)" -ForegroundColor White

Write-Host "`nDemo Flow Suggestions:" -ForegroundColor Yellow
Write-Host "  1. Login as admin - Show system management" -ForegroundColor White
Write-Host "  2. Login as demo_leader - Show project management and funding review" -ForegroundColor White
Write-Host "  3. Login as demo_member - Show task progress update" -ForegroundColor White
Write-Host "  4. Login as demo_core - Show core member permissions" -ForegroundColor White

Write-Host "`nGood luck with your presentation!" -ForegroundColor Green
