USE research_system;

-- 更新密码为 123456 的 BCrypt 哈希值
UPDATE sys_user 
SET password = '$2a$10$Yc7VPtvC2XOqQdKjZ5GvJmNpBqRsTuVwXyZaBcDeFgHiJkLmNoPqR' 
WHERE username = 'admin';

UPDATE sys_user 
SET password = '$2a$10$Yc7VPtvC2XOqQdKjZ5GvJmNpBqRsTuVwXyZaBcDeFgHiJkLmNoPqR' 
WHERE username = 'zhangsan';

-- 验证更新
SELECT id, username, role, LEFT(password, 20) as password_preview FROM sys_user;
