-- 更新现有任务的progress字段（基于status推断）
-- status: 0=未开始, 1=进行中, 2=已完成
UPDATE project_task SET progress = 0 WHERE status = 0;
UPDATE project_task SET progress = 50 WHERE status = 1;
UPDATE project_task SET progress = 100 WHERE status = 2;

-- 验证更新结果
SELECT id, title, status, progress FROM project_task;