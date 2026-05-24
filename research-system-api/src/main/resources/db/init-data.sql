-- ==========================================
-- 清除所有数据并重新初始化
-- ==========================================

USE research_system;

-- 1. 清除所有数据（按外键依赖顺序）
DELETE FROM system_log;
DELETE FROM funding_expense;
DELETE FROM funding_budget;
DELETE FROM document_version;
DELETE FROM document;
DELETE FROM project_task;
DELETE FROM achievement;
DELETE FROM project;
DELETE FROM team_member;
DELETE FROM team;
DELETE FROM sys_user;

-- 2. 重置自增ID
ALTER TABLE sys_user AUTO_INCREMENT = 1;
ALTER TABLE team AUTO_INCREMENT = 1;
ALTER TABLE team_member AUTO_INCREMENT = 1;
ALTER TABLE project AUTO_INCREMENT = 1;
ALTER TABLE project_task AUTO_INCREMENT = 1;
ALTER TABLE document AUTO_INCREMENT = 1;
ALTER TABLE document_version AUTO_INCREMENT = 1;
ALTER TABLE funding_budget AUTO_INCREMENT = 1;
ALTER TABLE funding_expense AUTO_INCREMENT = 1;
ALTER TABLE achievement AUTO_INCREMENT = 1;
ALTER TABLE system_log AUTO_INCREMENT = 1;

-- ==========================================
-- 插入用户数据
-- 密码统一为：123456
-- BCrypt加密后的密码：$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO
-- ==========================================

-- 管理员用户
INSERT INTO sys_user (username, password, real_name, role, status, department, student_id, email, phone) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '系统管理员', 'admin', 1, '信息中心', 'ADMIN001', 'admin@university.edu.cn', '13800000000');

-- 教师用户（团队负责人）
INSERT INTO sys_user (username, password, real_name, role, status, department, student_id, email, phone) VALUES
('prof_wang', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '王教授', 'leader', 1, '计算机学院', 'T2020001', 'wang.prof@university.edu.cn', '13800000001'),
('prof_li', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '李教授', 'leader', 1, '电子工程学院', 'T2020002', 'li.prof@university.edu.cn', '13800000002'),
('prof_zhang', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '张教授', 'leader', 1, '机械工程学院', 'T2020003', 'zhang.prof@university.edu.cn', '13800000003');

-- 核心成员用户
INSERT INTO sys_user (username, password, real_name, role, status, department, student_id, email, phone) VALUES
('teacher_chen', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '陈老师', 'core', 1, '计算机学院', 'T2021001', 'chen.teacher@university.edu.cn', '13800000004'),
('teacher_liu', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '刘老师', 'core', 1, '电子工程学院', 'T2021002', 'liu.teacher@university.edu.cn', '13800000005');

-- 普通用户（学生）
INSERT INTO sys_user (username, password, real_name, role, status, department, student_id, email, phone) VALUES
('member', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '测试成员', 'member', 1, '计算机学院', '2021099', 'member@university.edu.cn', '13800000099'),
('student_zhao', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '赵同学', 'member', 1, '计算机学院', '2021001', 'zhao.student@university.edu.cn', '13800000006'),
('student_qian', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '钱同学', 'user', 1, '计算机学院', '2021002', 'qian.student@university.edu.cn', '13800000007'),
('student_sun', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '孙同学', 'user', 1, '电子工程学院', '2021003', 'sun.student@university.edu.cn', '13800000008'),
('student_zhou', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '周同学', 'user', 1, '电子工程学院', '2021004', 'zhou.student@university.edu.cn', '13800000009'),
('student_wu', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '吴同学', 'user', 1, '机械工程学院', '2021005', 'wu.student@university.edu.cn', '13800000010'),
('student_zheng', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '郑同学', 'user', 1, '机械工程学院', '2021006', 'zheng.student@university.edu.cn', '13800000011');

-- ==========================================
-- 插入团队数据
-- ==========================================

INSERT INTO team (name, research_direction, description, leader_id, member_count, status) VALUES
('人工智能与机器学习研究团队', '人工智能、机器学习、深度学习', '致力于人工智能和机器学习领域的前沿研究，包括图像识别、自然语言处理等方向', 2, 5, 1),
('物联网与智能系统团队', '物联网、嵌入式系统、智能控制', '专注于物联网技术和智能控制系统的研究与应用开发', 3, 4, 1),
('先进制造技术研究团队', '先进制造、机器人技术、自动化', '研究先进制造技术和机器人自动化控制技术', 4, 3, 1);

-- ==========================================
-- 插入团队成员数据
-- ==========================================

-- 团队1成员（人工智能团队）
INSERT INTO team_member (team_id, user_id, role, permissions, join_type, status, join_time) VALUES
(1, 2, 'leader', '{"canEditProject":true,"canManageFunding":true,"canApproveExpense":true,"canManageMember":true,"canDeleteProject":true}', 'invite', 1, NOW()),
(1, 6, 'core', '{"canEditProject":true,"canManageFunding":false,"canApproveExpense":true,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(1, 7, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(1, 8, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(1, 9, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW());

-- 团队2成员（物联网团队）
INSERT INTO team_member (team_id, user_id, role, permissions, join_type, status, join_time) VALUES
(2, 3, 'leader', '{"canEditProject":true,"canManageFunding":true,"canApproveExpense":true,"canManageMember":true,"canDeleteProject":true}', 'invite', 1, NOW()),
(2, 7, 'core', '{"canEditProject":true,"canManageFunding":false,"canApproveExpense":true,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(2, 10, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(2, 11, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW());

-- 团队3成员（先进制造团队）
INSERT INTO team_member (team_id, user_id, role, permissions, join_type, status, join_time) VALUES
(3, 4, 'leader', '{"canEditProject":true,"canManageFunding":true,"canApproveExpense":true,"canManageMember":true,"canDeleteProject":true}', 'invite', 1, NOW()),
(3, 8, 'core', '{"canEditProject":true,"canManageFunding":false,"canApproveExpense":true,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW()),
(3, 12, 'member', '{"canEditProject":false,"canManageFunding":false,"canApproveExpense":false,"canManageMember":false,"canDeleteProject":false}', 'invite', 1, NOW());

-- ==========================================
-- 插入项目数据
-- ==========================================

INSERT INTO project (name, source, description, team_id, leader_id, total_funding, stage, progress, start_date, end_date, status) VALUES
('基于深度学习的图像识别系统研究', '国家自然科学基金', '研究基于深度学习的高效图像识别算法，应用于智能安防和医疗影像分析', 1, 2, 500000.00, '实施中', 45, '2024-01-01', '2025-12-31', 1),
('智慧校园物联网平台建设', '教育部重点项目', '构建智慧校园物联网平台，实现校园设备智能管理和数据采集', 2, 3, 300000.00, '实施中', 60, '2024-03-01', '2025-08-31', 1),
('工业机器人智能控制系统', '省级科技计划', '开发工业机器人智能控制系统，提高制造自动化水平', 3, 4, 800000.00, '立项', 15, '2024-06-01', '2026-05-31', 0);

-- ==========================================
-- 插入经费预算数据
-- ==========================================

INSERT INTO funding_budget (project_id, category, amount, description) VALUES
(1, '设备费', 200000.00, 'GPU服务器、高性能计算设备'),
(1, '劳务费', 150000.00, '研究生助研津贴'),
(1, '差旅费', 50000.00, '学术会议差旅'),
(1, '材料费', 100000.00, '实验材料、数据集采购'),
(2, '设备费', 120000.00, '物联网传感器、网关设备'),
(2, '材料费', 80000.00, '开发板、电子元器件'),
(2, '会议费', 50000.00, '项目研讨会议'),
(3, '设备费', 400000.00, '工业机器人、控制柜'),
(3, '劳务费', 200000.00, '研发人员工资'),
(3, '差旅费', 100000.00, '技术交流差旅'),
(3, '材料费', 100000.00, '机械零部件、传感器');

-- ==========================================
-- 插入文档数据
-- ==========================================

INSERT INTO document (title, content, type, project_id, author_id, version, status) VALUES
('图像识别系统需求分析文档', '本文档详细描述了图像识别系统的功能需求和技术要求...', '项目报告', 1, 2, 'v1.0', 1),
('深度学习算法调研报告', '调研当前主流深度学习算法在图像识别领域的应用...', '论文', 1, 6, 'v1.0', 1),
('物联网平台架构设计', '智慧校园物联网平台的整体架构设计方案...', '项目报告', 2, 3, 'v1.0', 1),
('传感器选型方案', '对比分析各类物联网传感器的性能和适用场景...', '数据', 2, 7, 'v1.0', 1);

-- ==========================================
-- 插入科研成果数据
-- ==========================================

INSERT INTO achievement (title, type, authors, publish_info, publish_date, abstract, keywords, team_id, project_id, creator_id, status) VALUES
('基于CNN的高效图像识别算法', '论文', '王教授, 陈老师, 赵同学', '计算机学报, 2024, 45(3): 123-135', '2024-06-15', '提出了一种基于卷积神经网络的高效图像识别算法，在多个数据集上取得了优异的识别精度', '深度学习, 图像识别, 卷积神经网络', 1, 1, 2, 1),
('一种物联网数据采集系统', '专利', '李教授, 孙同学', '发明专利, CN202410123456.7', '2024-08-20', '本发明公开了一种物联网数据采集系统，实现了多源异构数据的高效采集和处理', '物联网, 数据采集, 异构数据', 2, 2, 3, 1),
('智慧校园管理平台软件著作权', '软著', '李教授, 刘老师, 周同学', '软件著作权登记号：2024SR123456', '2024-09-10', '开发了一套智慧校园管理平台，实现了校园设备的智能化管理', '智慧校园, 物联网, 管理平台', 2, 2, 3, 1);

-- ==========================================
-- 插入经费支出数据
-- ==========================================

INSERT INTO funding_expense (project_id, category, amount, description, applicant_id, status, apply_time) VALUES
(1, '设备费', 150000.00, '购买GPU服务器一台', 2, 1, '2024-03-15 10:00:00'),
(1, '劳务费', 30000.00, '2024年第一季度研究生助研津贴', 2, 1, '2024-04-01 09:00:00'),
(2, '设备费', 80000.00, '购买物联网传感器套件', 3, 1, '2024-05-10 14:00:00'),
(2, '材料费', 20000.00, '购买开发板和电子元器件', 7, 0, '2024-06-20 16:00:00');

-- ==========================================
-- 插入项目任务数据
-- ==========================================

INSERT INTO project_task (project_id, title, description, assignee_id, priority, status, start_date, due_date) VALUES
(1, '数据集收集与预处理', '收集图像数据集并进行预处理和标注', 7, 2, 2, '2024-01-15', '2024-03-15'),
(1, '模型训练与优化', '使用CNN模型进行训练并优化性能', 6, 3, 1, '2024-03-20', '2024-08-20'),
(1, '系统开发与测试', '开发图像识别系统并进行测试', 8, 2, 0, '2024-09-01', '2024-12-31'),
(2, '需求分析与方案设计', '分析智慧校园需求并设计整体方案', 10, 2, 2, '2024-03-01', '2024-04-30'),
(2, '硬件设备采购与部署', '采购物联网设备并进行部署', 3, 3, 1, '2024-05-01', '2024-07-31'),
(3, '技术调研与方案论证', '调研工业机器人控制技术并论证方案', 12, 2, 0, '2024-06-01', '2024-08-31');

-- ==========================================
-- 验证数据
-- ==========================================

SELECT '用户数据' as 表名, COUNT(*) as 记录数 FROM sys_user
UNION ALL
SELECT '团队数据', COUNT(*) FROM team
UNION ALL
SELECT '团队成员', COUNT(*) FROM team_member
UNION ALL
SELECT '项目数据', COUNT(*) FROM project
UNION ALL
SELECT '经费预算', COUNT(*) FROM funding_budget
UNION ALL
SELECT '文档数据', COUNT(*) FROM document
UNION ALL
SELECT '科研成果', COUNT(*) FROM achievement
UNION ALL
SELECT '经费支出', COUNT(*) FROM funding_expense
UNION ALL
SELECT '项目任务', COUNT(*) FROM project_task;
