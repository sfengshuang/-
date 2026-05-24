USE research_system;

UPDATE sys_user 
SET password = '$2a$10$WVKtdqMoWiNXQN76/g19c.4.dmSRbTLLDSSO.HPFMSQaaIsM36Uey' 
WHERE username = 'zhangsan';

SELECT id, username, role, LEFT(password, 40) as password_hash FROM sys_user;
