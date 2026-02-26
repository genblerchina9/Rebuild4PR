-- ============================================================
-- 迁移脚本：砍掉组织 Level 3（部门），统一使用 sys_dept
-- 执行前请先备份数据库！
-- ============================================================

-- 1. 将 org level 3 记录插入 sys_dept（保留原 ID，确保合同等引用不断裂）
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order,
                      leader, phone, dept_category, org_id, status, deleted,
                      create_by, create_time, update_by, update_time, remark)
SELECT o.id, 0, o.org_name, o.org_code, o.sort_order,
       o.leader, NULL, 'NORMAL', o.parent_id, o.status, 0,
       'migration', NOW(), 'migration', NOW(),
       CONCAT('从sys_organization迁移,原ID=', o.id, ',原电话=', IFNULL(o.contact_phone,''))
FROM sys_organization o
WHERE o.org_level = 3 AND o.id NOT IN (SELECT id FROM sys_dept);

-- 2. 将 orgLevel=3 的用户改为指向门店(level 2)，dept_id 指向迁移后的部门
UPDATE sys_user u
JOIN sys_organization o ON u.org_id = o.id AND o.org_level = 3
SET u.dept_id = u.org_id,
    u.org_id = o.parent_id,
    u.org_level = 2;

-- 3. 更新 sys_user_login_org 中指向 level 3 的记录
UPDATE sys_user_login_org ulo
JOIN sys_organization o ON ulo.org_id = o.id AND o.org_level = 3
SET ulo.org_id = o.parent_id;

-- 4. 删除 level 4（团队）和 level 3（部门）的组织记录
DELETE FROM sys_organization WHERE org_level = 4;
DELETE FROM sys_organization WHERE org_level = 3;
