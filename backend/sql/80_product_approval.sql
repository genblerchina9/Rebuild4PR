-- ============================================================
-- 商品审核工作流：添加审核字段 + 迁移现有数据
-- ============================================================

-- 1. 添加审核相关字段
ALTER TABLE merchant_product
    ADD COLUMN approval_status VARCHAR(32) DEFAULT 'DRAFT' COMMENT '审核状态：DRAFT=草稿 APPROVED=已审核' AFTER status,
    ADD COLUMN approve_by VARCHAR(64) DEFAULT NULL COMMENT '审核人',
    ADD COLUMN approve_time DATETIME DEFAULT NULL COMMENT '审核时间';

-- 2. 现有数据自动审核通过（保证历史数据正常使用）
UPDATE merchant_product
SET approval_status = 'APPROVED', approve_by = 'system', approve_time = NOW()
WHERE approval_status IS NULL OR approval_status = 'DRAFT';

-- 3. 添加审核权限菜单
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status, create_by, create_time)
VALUES (12208, '商品审核', 1220, 9, '', NULL, 'F', 'merchant:product:approve', '#', 1, 1, 'admin', NOW());

-- 4. 授权给 admin(role_id=1)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 12208);
