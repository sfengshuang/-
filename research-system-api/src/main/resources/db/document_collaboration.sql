-- 文档评论表
CREATE TABLE IF NOT EXISTS document_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    document_id BIGINT NOT NULL COMMENT '文档ID',
    user_id BIGINT NOT NULL COMMENT '评论者ID',
    content TEXT NOT NULL COMMENT '评论内容',
    line_number INT COMMENT '行号（批注位置）',
    selected_text VARCHAR(500) COMMENT '选中的文本',
    parent_id BIGINT COMMENT '父评论ID（回复）',
    status TINYINT DEFAULT 0 COMMENT '状态：0-未解决, 1-已解决',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    FOREIGN KEY (document_id) REFERENCES document(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) COMMENT '文档评论表';

-- 文档权限表
CREATE TABLE IF NOT EXISTS document_permission (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    document_id BIGINT NOT NULL COMMENT '文档ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    permission_type VARCHAR(20) NOT NULL COMMENT '权限类型：view-查看, edit-编辑, admin-管理',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    FOREIGN KEY (document_id) REFERENCES document(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    UNIQUE KEY uk_doc_user (document_id, user_id)
) COMMENT '文档权限表';

-- 为document表添加权限控制字段
ALTER TABLE document 
ADD COLUMN IF NOT EXISTS access_level VARCHAR(20) DEFAULT 'team' COMMENT '访问级别：public-公开, team-团队, private-私有' 
AFTER status;

ALTER TABLE document 
ADD COLUMN IF NOT EXISTS allow_collaboration TINYINT(1) DEFAULT 1 COMMENT '是否允许协作编辑' 
AFTER access_level;
