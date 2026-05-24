-- ========================================
-- 科研成果库模块增强
-- 创建时间: 2026-04-16
-- ========================================

-- 1. 为achievement表添加新字段
ALTER TABLE achievement 
ADD COLUMN first_author VARCHAR(100) COMMENT '第一作者' 
AFTER authors;

ALTER TABLE achievement 
ADD COLUMN corresponding_author VARCHAR(100) COMMENT '通讯作者' 
AFTER first_author;

ALTER TABLE achievement 
ADD COLUMN patent_number VARCHAR(100) COMMENT '专利号' 
AFTER publish_info;

ALTER TABLE achievement 
ADD COLUMN journal_name VARCHAR(200) COMMENT '期刊名称' 
AFTER patent_number;

ALTER TABLE achievement 
ADD COLUMN doi VARCHAR(100) COMMENT 'DOI号' 
AFTER journal_name;

ALTER TABLE achievement 
ADD COLUMN issn VARCHAR(20) COMMENT 'ISSN号' 
AFTER doi;

ALTER TABLE achievement 
ADD COLUMN grant_date DATE COMMENT '授权日期' 
AFTER publish_date;

ALTER TABLE achievement 
ADD COLUMN level VARCHAR(50) COMMENT '成果级别：national-国家级, provincial-省级, university-校级' 
AFTER keywords;

ALTER TABLE achievement 
ADD COLUMN award_level VARCHAR(50) COMMENT '获奖等级：first-一等奖, second-二等奖, third-三等奖' 
AFTER level;

ALTER TABLE achievement 
ADD COLUMN attachment_name VARCHAR(200) COMMENT '附件名称' 
AFTER attachment_url;

ALTER TABLE achievement 
ADD COLUMN attachment_size BIGINT COMMENT '附件大小（字节）' 
AFTER attachment_name;

ALTER TABLE achievement 
ADD COLUMN view_count INT DEFAULT 0 COMMENT '浏览量' 
AFTER status;

ALTER TABLE achievement 
ADD COLUMN is_public TINYINT DEFAULT 1 COMMENT '是否公开：0-不公开, 1-公开' 
AFTER view_count;

ALTER TABLE achievement 
ADD COLUMN share_code VARCHAR(20) COMMENT '分享码' 
AFTER is_public;

-- 2. 创建成果作者表
CREATE TABLE IF NOT EXISTS achievement_author (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    achievement_id BIGINT NOT NULL COMMENT '成果ID',
    user_id BIGINT COMMENT '作者用户ID（如果已注册用户）',
    author_name VARCHAR(100) NOT NULL COMMENT '作者姓名',
    author_unit VARCHAR(200) COMMENT '作者单位',
    author_order INT NOT NULL COMMENT '作者顺序（从1开始）',
    author_type VARCHAR(50) COMMENT '作者类型：first-第一作者, corresponding-通讯作者, coauthor-共同作者',
    email VARCHAR(100) COMMENT '邮箱',
    is_registered TINYINT DEFAULT 0 COMMENT '是否已注册用户：0-否, 1-是',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (achievement_id) REFERENCES achievement(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    INDEX idx_achievement_id (achievement_id),
    INDEX idx_user_id (user_id),
    INDEX idx_author_order (author_order)
) COMMENT '成果作者表';

-- 3. 为现有成果生成分享码
UPDATE achievement 
SET share_code = CONCAT(
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1),
    SUBSTRING('ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789', FLOOR(1 + RAND() * 62), 1)
)
WHERE share_code IS NULL;

-- 4. 添加索引优化查询性能
ALTER TABLE achievement ADD INDEX idx_type (type);
ALTER TABLE achievement ADD INDEX idx_publish_date (publish_date);
ALTER TABLE achievement ADD INDEX idx_team_id (team_id);
ALTER TABLE achievement ADD INDEX idx_project_id (project_id);
ALTER TABLE achievement ADD INDEX idx_status (status);
ALTER TABLE achievement ADD INDEX idx_share_code (share_code);
ALTER TABLE achievement ADD INDEX idx_is_public (is_public);

-- 完成
