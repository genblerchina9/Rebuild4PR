-- 为admin用户添加权限矩阵访问权限
INSERT IGNORE INTO sys_user_permission (user_id, permission_id)
SELECT u.id, p.id
FROM sys_user u, sys_permission p
WHERE u.username = 'admin' AND p.permission_code IN (
    'system:permission-matrix:list',
    'system:permission-matrix:view',
    'system:permission-matrix:create',
    'system:permission-matrix:update',
    'system:permission-matrix:delete',
    'system:permission-matrix:export'
);

-- 如果权限不存在，先创建权限
INSERT IGNORE INTO sys_permission (permission_code, permission_name, permission_type, status, sort_order, create_time, update_time) VALUES
('system:permission-matrix:list', '权限矩阵列表', 'MENU', 1, 1, NOW(), NOW()),
('system:permission-matrix:view', '权限矩阵查看', 'BUTTON', 1, 2, NOW(), NOW()),
('system:permission-matrix:create', '权限矩阵创建', 'BUTTON', 1, 3, NOW(), NOW()),
('system:permission-matrix:update', '权限矩阵更新', 'BUTTON', 1, 4, NOW(), NOW()),
('system:permission-matrix:delete', '权限矩阵删除', 'BUTTON', 1, 5, NOW(), NOW()),
('system:permission-matrix:export', '权限矩阵导出', 'BUTTON', 1, 6, NOW(), NOW());