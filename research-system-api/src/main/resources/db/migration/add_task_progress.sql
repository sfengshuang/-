-- 为project_task表添加progress字段
ALTER TABLE project_task ADD COLUMN progress INT DEFAULT 0 COMMENT '任务进度 0-100';

-- 更新现有任务的进度（根据状态推断）
UPDATE project_task SET progress = 0 WHERE status = 0;
UPDATE project_task SET progress = 50 WHERE status = 1;
UPDATE project_task SET progress = 100 WHERE status = 2;
