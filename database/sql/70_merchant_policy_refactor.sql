-- ============================================================
-- 招商政策业务重构 - 数据库迁移脚本
-- 版本: 70
-- 说明: 为 merchant_policy 表新增大政策/资源政策层级字段
-- ============================================================

-- 1. 新增 5 个核心字段
ALTER TABLE merchant_policy ADD COLUMN org_id BIGINT DEFAULT NULL COMMENT '项目/门店ID' AFTER id;
ALTER TABLE merchant_policy ADD COLUMN `year` INT DEFAULT NULL COMMENT '年度' AFTER org_id;
ALTER TABLE merchant_policy ADD COLUMN policy_level TINYINT DEFAULT 0 COMMENT '0=大政策(基准) 1=资源政策' AFTER `year`;
ALTER TABLE merchant_policy ADD COLUMN parent_policy_id BIGINT DEFAULT NULL COMMENT '所属大政策ID' AFTER policy_level;
ALTER TABLE merchant_policy ADD COLUMN asset_id BIGINT DEFAULT NULL COMMENT '绑定具体资源ID' AFTER parent_policy_id;

-- 2. business_type_id 改为可空（新流程中业态非必填）
ALTER TABLE merchant_policy MODIFY COLUMN business_type_id BIGINT DEFAULT NULL COMMENT '业态分类ID';

-- 3. create_by / update_by 改为可空（自动填充，不应强制 NOT NULL）
ALTER TABLE merchant_policy MODIFY COLUMN create_by VARCHAR(64) DEFAULT '' COMMENT '创建者';
ALTER TABLE merchant_policy MODIFY COLUMN update_by VARCHAR(64) DEFAULT '' COMMENT '更新者';

-- 4. 创建索引
CREATE INDEX idx_policy_org_year ON merchant_policy(org_id, `year`, policy_level);
CREATE INDEX idx_policy_parent ON merchant_policy(parent_policy_id);
CREATE INDEX idx_policy_asset ON merchant_policy(asset_id, policy_level);

-- 5. 存量数据处理（将已有政策标记为大政策）
UPDATE merchant_policy SET policy_level = 0 WHERE policy_level IS NULL;
