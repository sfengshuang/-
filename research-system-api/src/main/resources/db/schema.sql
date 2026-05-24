-- 创建数据库
CREATE DATABASE IF NOT EXISTS research_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE research_system;

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(100) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    avatar VARCHAR(255) COMMENT '头像URL',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '电话',
    student_id VARCHAR(20) COMMENT '学号/工号',
    department VARCHAR(100) COMMENT '院系',
    role VARCHAR(20) DEFAULT 'member' COMMENT '角色：admin-管理员, leader-负责人, core-核心成员, member-普通成员',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用, 1-正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除：0-未删除, 1-已删除'
) COMMENT '用户表';

-- 科研团队表
CREATE TABLE IF NOT EXISTS team (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(100) NOT NULL COMMENT '团队名称',
    research_direction VARCHAR(255) COMMENT '研究方向',
    description TEXT COMMENT '团队简介',
    leader_id BIGINT NOT NULL COMMENT '负责人ID',
    member_count INT DEFAULT 0 COMMENT '成员数量',
    status TINYINT DEFAULT 1 COMMENT '状态：0-禁用, 1-正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (leader_id) REFERENCES sys_user(id)
) COMMENT '科研团队表';

-- 团队成员表
CREATE TABLE IF NOT EXISTS team_member (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    team_id BIGINT NOT NULL COMMENT '团队ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role VARCHAR(20) DEFAULT 'member' COMMENT '角色：leader-负责人, core-核心成员, member-普通成员',
    join_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    FOREIGN KEY (team_id) REFERENCES team(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    UNIQUE KEY uk_team_user (team_id, user_id)
) COMMENT '团队成员表';

-- 科研项目表
CREATE TABLE IF NOT EXISTS project (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    name VARCHAR(200) NOT NULL COMMENT '项目名称',
    source VARCHAR(100) COMMENT '项目来源',
    description TEXT COMMENT '项目简介',
    team_id BIGINT COMMENT '所属团队ID',
    leader_id BIGINT NOT NULL COMMENT '主持人ID',
    total_funding DECIMAL(15, 2) DEFAULT 0 COMMENT '经费总额',
    stage VARCHAR(20) DEFAULT '立项' COMMENT '阶段：立项, 实施中, 结题',
    progress INT DEFAULT 0 COMMENT '进度百分比',
    start_date DATE COMMENT '开始日期',
    end_date DATE COMMENT '结束日期',
    status TINYINT DEFAULT 0 COMMENT '状态：0-待审核, 1-进行中, 2-已完成, 3-已拒绝',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (team_id) REFERENCES team(id),
    FOREIGN KEY (leader_id) REFERENCES sys_user(id)
) COMMENT '科研项目表';

-- 项目任务表
CREATE TABLE IF NOT EXISTS project_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    project_id BIGINT NOT NULL COMMENT '项目ID',
    title VARCHAR(200) NOT NULL COMMENT '任务标题',
    description TEXT COMMENT '任务描述',
    assignee_id BIGINT COMMENT '负责人ID',
    priority TINYINT DEFAULT 1 COMMENT '优先级：1-低, 2-中, 3-高',
    status TINYINT DEFAULT 0 COMMENT '状态：0-待处理, 1-进行中, 2-已完成',
    start_date DATE COMMENT '开始日期',
    due_date DATE COMMENT '截止日期',
    completed_date DATE COMMENT '完成日期',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (project_id) REFERENCES project(id),
    FOREIGN KEY (assignee_id) REFERENCES sys_user(id)
) COMMENT '项目任务表';

-- 文档表
CREATE TABLE IF NOT EXISTS document (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    title VARCHAR(200) NOT NULL COMMENT '文档标题',
    content LONGTEXT COMMENT '文档内容',
    type VARCHAR(50) COMMENT '文档类型：报告, 数据, 论文, 其他',
    project_id BIGINT COMMENT '所属项目ID',
    author_id BIGINT NOT NULL COMMENT '作者ID',
    version VARCHAR(20) DEFAULT 'v1.0' COMMENT '版本号',
    file_url VARCHAR(500) COMMENT '文件URL',
    file_size BIGINT COMMENT '文件大小',
    status TINYINT DEFAULT 1 COMMENT '状态：0-草稿, 1-已发布',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (project_id) REFERENCES project(id),
    FOREIGN KEY (author_id) REFERENCES sys_user(id)
) COMMENT '文档表';

-- 文档版本表
CREATE TABLE IF NOT EXISTS document_version (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    document_id BIGINT NOT NULL COMMENT '文档ID',
    version VARCHAR(20) NOT NULL COMMENT '版本号',
    content LONGTEXT COMMENT '文档内容',
    editor_id BIGINT NOT NULL COMMENT '编辑者ID',
    edit_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '编辑时间',
    comment VARCHAR(255) COMMENT '版本说明',
    FOREIGN KEY (document_id) REFERENCES document(id),
    FOREIGN KEY (editor_id) REFERENCES sys_user(id)
) COMMENT '文档版本表';

-- 经费预算表
CREATE TABLE IF NOT EXISTS funding_budget (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    project_id BIGINT NOT NULL COMMENT '项目ID',
    category VARCHAR(50) NOT NULL COMMENT '费用类别：设备费, 差旅费, 会议费, 材料费, 劳务费, 其他',
    amount DECIMAL(15, 2) NOT NULL COMMENT '预算金额',
    description VARCHAR(255) COMMENT '说明',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (project_id) REFERENCES project(id)
) COMMENT '经费预算表';

-- 经费支出表
CREATE TABLE IF NOT EXISTS funding_expense (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    project_id BIGINT NOT NULL COMMENT '项目ID',
    category VARCHAR(50) NOT NULL COMMENT '费用类别',
    amount DECIMAL(15, 2) NOT NULL COMMENT '支出金额',
    description TEXT COMMENT '支出说明',
    invoice_url VARCHAR(500) COMMENT '发票图片URL',
    applicant_id BIGINT NOT NULL COMMENT '申请人ID',
    apply_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    status TINYINT DEFAULT 0 COMMENT '状态：0-待审核, 1-已通过, 2-已拒绝',
    reviewer_id BIGINT COMMENT '审核人ID',
    review_time DATETIME COMMENT '审核时间',
    review_comment VARCHAR(255) COMMENT '审核意见',
    FOREIGN KEY (project_id) REFERENCES project(id),
    FOREIGN KEY (applicant_id) REFERENCES sys_user(id),
    FOREIGN KEY (reviewer_id) REFERENCES sys_user(id)
) COMMENT '经费支出表';

-- 科研成果表
CREATE TABLE IF NOT EXISTS achievement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    title VARCHAR(300) NOT NULL COMMENT '成果名称',
    type VARCHAR(50) NOT NULL COMMENT '成果类型：论文, 专利, 软著, 获奖, 其他',
    authors VARCHAR(500) COMMENT '作者列表',
    publish_info VARCHAR(500) COMMENT '发表信息（期刊/专利号等）',
    publish_date DATE COMMENT '发表时间',
    abstract TEXT COMMENT '摘要',
    keywords VARCHAR(255) COMMENT '关键词',
    attachment_url VARCHAR(500) COMMENT '附件URL',
    team_id BIGINT COMMENT '所属团队ID',
    project_id BIGINT COMMENT '所属项目ID',
    creator_id BIGINT NOT NULL COMMENT '创建者ID',
    status TINYINT DEFAULT 1 COMMENT '状态：0-草稿, 1-已发布',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (team_id) REFERENCES team(id),
    FOREIGN KEY (project_id) REFERENCES project(id),
    FOREIGN KEY (creator_id) REFERENCES sys_user(id)
) COMMENT '科研成果表';

-- 系统日志表
CREATE TABLE IF NOT EXISTS system_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id BIGINT COMMENT '用户ID',
    username VARCHAR(50) COMMENT '用户名',
    action VARCHAR(100) NOT NULL COMMENT '操作',
    method VARCHAR(200) COMMENT '请求方法',
    params TEXT COMMENT '请求参数',
    ip VARCHAR(50) COMMENT 'IP地址',
    result VARCHAR(20) COMMENT '结果：成功/失败',
    error_msg TEXT COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) COMMENT '系统日志表';

-- 插入默认管理员用户（密码：123456）
INSERT INTO sys_user (username, password, real_name, role, status, department) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '管理员', 'admin', 1, '信息中心'),
('zhangsan', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '张三', 'leader', 1, '计算机学院');
