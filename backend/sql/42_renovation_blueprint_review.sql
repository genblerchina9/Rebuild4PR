-- =====================================================
-- 42: 装修审图功能 - 新增审图相关字段及权限
-- =====================================================

-- 1. merchant_renovation 表新增审图字段
ALTER TABLE merchant_renovation
    ADD COLUMN blueprint_attachments TEXT COMMENT '图纸附件JSON [{name,url,size}]' AFTER attachments,
    ADD COLUMN blueprint_submit_date DATE COMMENT '图纸提交日期' AFTER blueprint_attachments,
    ADD COLUMN blueprint_submit_by VARCHAR(64) COMMENT '图纸提交人' AFTER blueprint_submit_date,
    ADD COLUMN blueprint_submission_count INT DEFAULT 0 COMMENT '图纸提交次数' AFTER blueprint_submit_by,
    ADD COLUMN blueprint_review_date DATE COMMENT '审图日期' AFTER blueprint_submission_count,
    ADD COLUMN blueprint_review_by VARCHAR(64) COMMENT '审图审核人' AFTER blueprint_review_date,
    ADD COLUMN blueprint_review_result VARCHAR(32) COMMENT '审图结果：APPROVED/REJECTED' AFTER blueprint_review_by,
    ADD COLUMN blueprint_reject_reason TEXT COMMENT '审图驳回原因' AFTER blueprint_review_result,
    ADD COLUMN blueprint_review_remark TEXT COMMENT '审图审核备注' AFTER blueprint_reject_reason;

-- 2. 新增审图按钮权限（parent_id=1410 为开业筹备管理菜单，id 延续 1418/1419）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(1418, '提交审图', 1410, 10, '', NULL, 'F', 1, 1, 'operation:renovation:blueprint:submit', '#', 'admin', NOW()),
(1419, '审图审批', 1410, 11, '', NULL, 'F', 1, 1, 'operation:renovation:blueprint:review', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- 3. 角色授权
-- 超级管理员(role_id=1)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 1418), (1, 1419);
-- 运营经理(role_id=2)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 1418), (2, 1419);
-- 招商经理(role_id=3) - 可提交审图
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 1418);
