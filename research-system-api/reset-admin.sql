-- 更新admin用户密码为123456的BCrypt加密
UPDATE sys_user SET password = '$2a$10$4WgvDSz/YKUhegQAnFtxR.ywDY957aCUZB6g3iOyQxMao9voE0HNW' WHERE username = 'admin';
