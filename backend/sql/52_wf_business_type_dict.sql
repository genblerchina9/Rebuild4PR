-- ============================================================
-- 工作流业务类型字典表
-- 消除前后端硬编码的业务类型，支持动态扩展
-- ============================================================

CREATE TABLE IF NOT EXISTS wf_business_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type_code VARCHAR(64) NOT NULL COMMENT '类型编码，如 CONTRACT_RENEWAL',
    type_name VARCHAR(128) NOT NULL COMMENT '中文名称',
    type_name_en VARCHAR(128) DEFAULT NULL COMMENT '英文名称',
    parent_code VARCHAR(64) DEFAULT NULL COMMENT '父级编码，如 CONTRACT_RENEWAL 的父级是 CONTRACT',
    icon VARCHAR(64) DEFAULT NULL COMMENT '图标名(预留)',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '1=启用 0=停用',
    deleted TINYINT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_type_code (type_code)
) COMMENT='工作流业务类型字典' DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 初始数据
INSERT INTO wf_business_type (type_code, type_name, type_name_en, parent_code, sort_order) VALUES
('CONTRACT',           '合同',     'Contract',           NULL,       1),
('CONTRACT_NEW',       '合同新签', 'New Contract',       'CONTRACT', 2),
('CONTRACT_RENEWAL',   '合同续签', 'Contract Renewal',   'CONTRACT', 3),
('CONTRACT_AMENDMENT', '合同变更', 'Contract Amendment', 'CONTRACT', 4),
('MERCHANT',           '招商',     'Merchant',           NULL,       10),
('OTHER',              '其他',     'Other',              NULL,       99);

-- ============================================================
-- 修复：为已部署但缺少 wf_business_process 绑定的流程定义补充记录
-- 部署流程定义时应自动创建绑定（已在代码中修复），此处补充历史数据
-- ============================================================
INSERT INTO wf_business_process (business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, auto_start, callback_class, status, sort_order)
SELECT
    pd.business_type,
    pd.process_name,
    pd.id,
    pd.process_key,
    pd.process_name,
    'SUBMIT',
    0,
    (SELECT bp2.callback_class FROM wf_business_process bp2
     INNER JOIN wf_business_type bt ON bt.type_code = pd.business_type
     WHERE bp2.business_type = bt.parent_code AND bp2.deleted = 0 AND bp2.status = 1
     LIMIT 1),
    1,
    0
FROM wf_process_definition pd
WHERE pd.deployed = 1
  AND pd.status = 1
  AND pd.deleted = 0
  AND pd.business_type IS NOT NULL
  AND pd.business_type != ''
  AND NOT EXISTS (
      SELECT 1 FROM wf_business_process bp
      WHERE bp.business_type = pd.business_type
        AND bp.deleted = 0
  );
