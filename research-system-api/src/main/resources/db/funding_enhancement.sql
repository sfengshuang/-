-- 经费审核日志表
CREATE TABLE IF NOT EXISTS funding_audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    expense_id BIGINT NOT NULL COMMENT '报销ID',
    audit_type VARCHAR(50) NOT NULL COMMENT '审核类型：leader_review-主持人审核, admin_review-管理员复核',
    auditor_id BIGINT NOT NULL COMMENT '审核人ID',
    action TINYINT NOT NULL COMMENT '操作：1-通过, 2-拒绝',
    comment VARCHAR(500) COMMENT '审核意见',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    FOREIGN KEY (expense_id) REFERENCES funding_expense(id),
    FOREIGN KEY (auditor_id) REFERENCES sys_user(id)
) COMMENT '经费审核日志表';

-- 为funding_expense表添加管理员复核字段
ALTER TABLE funding_expense 
ADD COLUMN admin_reviewer_id BIGINT COMMENT '管理员复核ID' 
AFTER review_comment;

ALTER TABLE funding_expense 
ADD COLUMN admin_review_time DATETIME COMMENT '管理员复核时间' 
AFTER admin_reviewer_id;

ALTER TABLE funding_expense 
ADD COLUMN admin_review_comment VARCHAR(500) COMMENT '管理员复核意见' 
AFTER admin_review_time;

-- 添加外键约束
ALTER TABLE funding_expense
ADD CONSTRAINT fk_admin_reviewer 
FOREIGN KEY (admin_reviewer_id) REFERENCES sys_user(id);
