-- ============================================================
-- 开业筹备管理增强 - 数据库迁移脚本
-- 1. merchant_renovation 主表新增 11 个字段
-- 2. 新建 renovation_fee 子表（装修费用记录）
-- 3. 新建 renovation_progress 子表（施工进度记录）
-- ============================================================

-- ============================================================
-- 1. merchant_renovation 主表新增字段
-- ============================================================

ALTER TABLE merchant_renovation
  ADD COLUMN renovation_type VARCHAR(32) DEFAULT NULL COMMENT '装修类型：STANDARD/SIMPLE/MAJOR' AFTER renovation_description,
  ADD COLUMN renovation_budget DECIMAL(12,2) DEFAULT NULL COMMENT '装修预算（万元）' AFTER renovation_type,
  ADD COLUMN merchant_contact VARCHAR(64) DEFAULT NULL COMMENT '商户联系人' AFTER renovation_budget,
  ADD COLUMN merchant_contact_phone VARCHAR(32) DEFAULT NULL COMMENT '商户联系电话' AFTER merchant_contact,
  ADD COLUMN construction_permit VARCHAR(64) DEFAULT NULL COMMENT '施工许可证号' AFTER renovation_company,
  ADD COLUMN entry_notice_confirmed TINYINT(1) DEFAULT 0 COMMENT '进场须知已确认：0否 1是' AFTER construction_permit,
  ADD COLUMN entry_remark TEXT DEFAULT NULL COMMENT '进场备注' AFTER entry_notice_confirmed,
  ADD COLUMN acceptance_checklist TEXT DEFAULT NULL COMMENT '验收检查项JSON' AFTER acceptance_remark,
  ADD COLUMN rectification_deadline DATE DEFAULT NULL COMMENT '整改期限（验收驳回时）' AFTER acceptance_checklist,
  ADD COLUMN license_checklist TEXT DEFAULT NULL COMMENT '证照核验JSON' AFTER rectification_deadline,
  ADD COLUMN opening_remark TEXT DEFAULT NULL COMMENT '开业备注' AFTER license_checklist;


-- ============================================================
-- 2. 新建 renovation_fee 子表（装修费用记录）
-- 说明：运营只产生费用记录，不做收款操作（收款由财务完成）
-- ============================================================

CREATE TABLE IF NOT EXISTS renovation_fee (
  id              BIGINT       NOT NULL COMMENT '主键（雪花ID）',
  renovation_id   BIGINT       NOT NULL COMMENT '关联开业筹备ID',
  fee_item_id     BIGINT       DEFAULT NULL COMMENT '引用 base_fee_item.id（可为空=自定义费用）',
  fee_name        VARCHAR(128) NOT NULL COMMENT '费用名称（冗余存储）',
  amount          DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '应收金额（元）',
  is_refundable   TINYINT(1)   DEFAULT 0 COMMENT '是否可退：0否 1是',
  remark          VARCHAR(500) DEFAULT NULL COMMENT '备注',
  sort_order      INT          DEFAULT 0 COMMENT '排序',
  deleted         TINYINT(1)   DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
  create_by       VARCHAR(64)  DEFAULT NULL COMMENT '创建人',
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(64)  DEFAULT NULL COMMENT '更新人',
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  INDEX idx_renovation_id (renovation_id),
  INDEX idx_fee_item_id (fee_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='装修费用记录';


-- ============================================================
-- 3. 新建 renovation_progress 子表（施工进度/整改记录）
-- ============================================================

CREATE TABLE IF NOT EXISTS renovation_progress (
  id                      BIGINT       NOT NULL COMMENT '主键（雪花ID）',
  renovation_id           BIGINT       NOT NULL COMMENT '关联开业筹备ID',
  type                    VARCHAR(32)  NOT NULL COMMENT '类型：PROGRESS/RECTIFICATION',
  progress_stage          VARCHAR(32)  DEFAULT NULL COMMENT '施工进度阶段：PREPARATION/CONSTRUCTION/FINISHING/SELF_CHECK',
  description             TEXT         DEFAULT NULL COMMENT '进度说明 / 整改问题',
  rectification_deadline  DATE         DEFAULT NULL COMMENT '整改期限（整改通知用）',
  attachments             TEXT         DEFAULT NULL COMMENT '附件JSON',
  deleted                 TINYINT(1)   DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
  create_by               VARCHAR(64)  DEFAULT NULL COMMENT '操作人',
  create_time             DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (id),
  INDEX idx_renovation_id (renovation_id),
  INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='施工进度/整改记录';
