-- 签约公司表
-- 用于管理集团/门店下的多个法人主体（如：商管公司收租金、物业公司收物业费）
CREATE TABLE IF NOT EXISTS sys_sign_company (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  org_id BIGINT NOT NULL COMMENT '所属组织ID（集团或门店）',
  company_name VARCHAR(200) NOT NULL COMMENT '公司名称',
  company_code VARCHAR(50) NULL COMMENT '公司编码（统一社会信用代码）',
  legal_person VARCHAR(50) NULL COMMENT '法定代表人',
  contact_phone VARCHAR(20) NULL COMMENT '联系电话',
  address VARCHAR(300) NULL COMMENT '注册地址',
  bank_name VARCHAR(100) NULL COMMENT '开户银行',
  bank_account VARCHAR(50) NULL COMMENT '银行账号',
  business_scope VARCHAR(500) NULL COMMENT '经营范围（如：租金、物业费、水电费等）',
  sort_order INT DEFAULT 0 COMMENT '排序',
  status INT DEFAULT 1 COMMENT '状态：1启用 0停用',
  remark VARCHAR(500) NULL COMMENT '备注',
  deleted INT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
  create_by VARCHAR(64) NULL COMMENT '创建者',
  create_time DATETIME NULL COMMENT '创建时间',
  update_by VARCHAR(64) NULL COMMENT '更新者',
  update_time DATETIME NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  INDEX idx_org_id (org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签约公司表';
