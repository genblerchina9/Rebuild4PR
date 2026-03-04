-- ==========================================
-- 合同续签与变更管理 - 数据库初始化
-- ==========================================

-- 1. merchant_contract 表新增字段
ALTER TABLE merchant_contract
  ADD COLUMN contract_type VARCHAR(20) NOT NULL DEFAULT 'NEW'
    COMMENT '合同类型: NEW-新签, RENEWAL-续签'
    AFTER contract_no,
  ADD COLUMN parent_contract_id BIGINT DEFAULT NULL
    COMMENT '原合同ID(续签时指向被续签的合同)'
    AFTER contract_type,
  ADD COLUMN root_contract_id BIGINT DEFAULT NULL
    COMMENT '根合同ID(合同链路首节点，新签时=自身ID)'
    AFTER parent_contract_id,
  ADD COLUMN version INT NOT NULL DEFAULT 1
    COMMENT '合同版本号(每次变更+1)'
    AFTER root_contract_id;

-- 索引
ALTER TABLE merchant_contract
  ADD INDEX idx_parent_contract_id (parent_contract_id),
  ADD INDEX idx_root_contract_id (root_contract_id);

-- 2. 合同变更申请表
CREATE TABLE IF NOT EXISTS contract_amendment (
  id                   BIGINT       NOT NULL COMMENT '主键',
  amendment_no         VARCHAR(50)  NOT NULL COMMENT '变更编号(BG-原合同号-序号)',
  contract_id          BIGINT       NOT NULL COMMENT '目标合同ID',
  contract_no          VARCHAR(50)           COMMENT '合同编号(冗余)',

  -- 变更类型
  amendment_type       VARCHAR(30)  NOT NULL COMMENT '变更类型: RENT-租金, RATE-扣率, TERM-租期, FEE-费用, COMPREHENSIVE-综合',
  reason               TEXT                  COMMENT '变更原因',
  effective_date       DATE                  COMMENT '变更生效日期',

  -- 变更数据（JSON）
  before_snapshot      MEDIUMTEXT   NOT NULL COMMENT '变更前合同完整快照(JSON)',
  after_data           MEDIUMTEXT            COMMENT '变更后数据(JSON，仅含变更字段)',
  change_fields        VARCHAR(500)          COMMENT '变更字段列表(逗号分隔)',
  change_summary       TEXT                  COMMENT '变更摘要(系统自动生成)',

  -- 审批状态
  status               VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PENDING/APPROVED/REJECTED',
  approval_instance_id BIGINT                COMMENT '工作流实例ID',

  -- 应用记录
  applied_time         DATETIME              COMMENT '变更应用时间(审批通过后写入)',
  applied_by           VARCHAR(50)           COMMENT '应用人',

  -- 审计字段
  create_by            VARCHAR(50),
  create_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by            VARCHAR(50),
  update_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted              TINYINT      NOT NULL DEFAULT 0,

  PRIMARY KEY (id),
  INDEX idx_contract_id (contract_id),
  INDEX idx_amendment_no (amendment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同变更申请表';

-- 3. 合同历史版本表
CREATE TABLE IF NOT EXISTS contract_history (
  id                   BIGINT       NOT NULL COMMENT '主键',
  contract_id          BIGINT       NOT NULL COMMENT '合同ID',
  version              INT          NOT NULL COMMENT '版本号',
  action_type          VARCHAR(20)  NOT NULL COMMENT '操作类型: INITIAL-初始存档, AMENDMENT-变更存档, RENEWAL-续签存档',
  action_ref_id        BIGINT                COMMENT '关联记录ID(变更申请ID或续签合同ID)',

  -- 快照数据
  snapshot_json        MEDIUMTEXT   NOT NULL COMMENT '完整合同数据JSON快照(含分段、费用等)',
  change_summary       TEXT                  COMMENT '变更摘要',

  -- 审计
  operator             VARCHAR(50)           COMMENT '操作人',
  create_time          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (id),
  INDEX idx_contract_id (contract_id),
  INDEX idx_contract_version (contract_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同历史版本表';

-- 4. 通知模板（变更审批）
-- 在 NotificationTemplateRegistry 中通过代码注册，无需SQL
