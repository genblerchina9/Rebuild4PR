# 联营合同功能模块 - 共识文档

> 版本: v1.1
> 日期: 2026-03-28
> 状态: ✅ UI原型已确认
> 最近更新: 更新扣率设置表结构（支持用户自定义扣率名称）

---

## 一、需求概述

### 1.1 业务背景

当前系统已实现**租赁合同**模块（应收模式：商户向商场支付租金）。现需新增**联营合同**模块（应付模式：商场根据商户销售业绩向商户结算分成）。

### 1.2 核心差异对比

| 维度 | 租赁合同 | 联营合同 |
|------|---------|---------|
| 资金方向 | 应收（商户→商场） | 应付（商场→商户） |
| 结算依据 | 固定租金+费用 | 销售扣点+保底 |
| 收入确定性 | 固定收益 | 浮动收益（依赖销售） |
| 风险承担 | 商户承担经营风险 | 商场与商户共担风险 |
| 数据来源 | 手工录入 | POS销售数据 |

### 1.3 功能边界

**包含**：
- 联营合同全生命周期管理（创建→审批→执行→续签/变更→终止）
- 保底销售与扣率配置（阶梯式、按年度分段）
- 销售数据同步（从POS系统）
- 月度结算单生成
- 季度/年度清算（多退少补）
- 预付款管理
- 工作流审批集成

**不包含**：
- 租赁合同相关功能（已有）
- 会员系统
- 促销活动管理

---

## 二、核心业务逻辑

### 2.1 结算模式

联营合同支持以下结算模式：

#### 模式1：纯扣点
- 无保底要求
- 按实际销售额 × 扣率计算
- 适合成熟品牌

#### 模式2：保底销售（最常用）
- 月度保底销售 × 保底扣率 = 月保底分成
- 实际销售 > 保底时：超出部分按目标扣率计算
- 实际销售 < 保底时：按保底计算，差额累计待清算

#### 模式3：保底+目标销售
- 保底扣率（较高，如15%）：保障商场基本收益
- 目标扣率（较低，如8%）：激励商户提升销售
- 超目标部分可设更低扣率（阶梯）

### 2.2 阶梯扣率规则

当销售额达到不同区间时，应用不同扣率：

```
示例：
  0 ~ 50万：扣率 12%
  50万 ~ 100万：扣率 10%
  100万以上：扣率 8%
```

**计算方式**：
- 分段计算：每个区间的销售额 × 该区间扣率，累加
- 或整体计算：总销售额 × 最高档扣率（取优惠）

### 2.3 清算逻辑

#### 区间清算（季度/年度）
- 在保底区段结束时进行
- 比较累计实际销售 vs 累计保底销售
- 差额多退少补

#### 累计清算
- 跨区段累计未达标差额
- 在合同终止时一次性清算

**清算公式**：
```
应付金额 = MAX(保底分成, 实际分成)
清算差额 = 应付金额 - 已结算金额
```

### 2.4 支付手续费

按商户使用的支付方式扣除手续费（可选配置，如不需要可跳过）：

| 支付方式 | 手续费率 | 承担方 |
|---------|---------|--------|
| 现金 | 0% | - |
| 微信支付 | 0.6% | 商户承担（从结算款扣除） |
| 支付宝 | 0.6% | 商户承担 |
| 银行卡 | 0.8% | 商户承担 |

### 2.5 销售数据录入

**一期方案**：手动录入销售数据
- 在结算单页面提供"录入销售数据"功能
- 支持按支付方式分别录入（现金、微信、支付宝、银行卡）
- 数据保存到 `joint_guarantee_monthly.actual_sales`

**后续扩展**：预留POS数据同步接口，待POS系统对接后再实现自动同步

---

## 三、数据库设计

### 3.1 联营合同主表 `joint_contract`

```sql
CREATE TABLE `joint_contract` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_no` varchar(32) NOT NULL COMMENT '合同编号',
  `merchant_id` bigint NOT NULL COMMENT '商户ID',
  `merchant_name` varchar(100) DEFAULT NULL COMMENT '商户名称（冗余）',
  `brand_id` bigint DEFAULT NULL COMMENT '品牌ID',
  `brand_name` varchar(100) DEFAULT NULL COMMENT '品牌名称（冗余）',

  -- 合同期限
  `start_date` date NOT NULL COMMENT '合同开始日期',
  `end_date` date NOT NULL COMMENT '合同结束日期',
  `sign_date` date DEFAULT NULL COMMENT '签订日期',

  -- 结算配置
  `settlement_mode` varchar(20) NOT NULL DEFAULT 'COMMISSION' COMMENT '结算模式：COMMISSION纯扣点/GUARANTEE保底/GUARANTEE_TARGET保底+目标',
  `default_commission_rate` decimal(5,2) DEFAULT NULL COMMENT '默认扣率（纯扣点模式）',
  `settlement_day` int DEFAULT 5 COMMENT '结算日（每月第几天）',
  `payment_fee_bearer` varchar(20) DEFAULT 'MERCHANT' COMMENT '支付手续费承担方：MERCHANT商户/MALL商场',

  -- 保证金（汇总展示，实际数据在 merchant_deposit）
  `deposit_amount` decimal(12,2) DEFAULT 0.00 COMMENT '保证金总额',

  -- 状态
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT草稿/PENDING审批中/EFFECTIVE生效中/EXPIRED已过期/TERMINATED已终止',
  `workflow_instance_id` varchar(64) DEFAULT NULL COMMENT '工作流实例ID',

  -- 来源
  `source_type` varchar(20) DEFAULT NULL COMMENT '来源：NEW新建/RENEW续签/CHANGE变更',
  `source_contract_id` bigint DEFAULT NULL COMMENT '来源合同ID',

  -- 审计
  `remark` text COMMENT '备注',
  `deleted` tinyint DEFAULT 0 COMMENT '删除标记',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_no` (`contract_no`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营合同主表';
```

### 3.2 合同-铺位关联表 `joint_contract_shop`

```sql
CREATE TABLE `joint_contract_shop` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `shop_id` bigint NOT NULL COMMENT '铺位ID',
  `shop_name` varchar(100) DEFAULT NULL COMMENT '铺位名称（冗余）',
  `deleted` tinyint DEFAULT 0 COMMENT '删除标记',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_shop` (`contract_id`, `shop_id`),
  KEY `idx_shop_id` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营合同-铺位关联表';
```

### 3.3 保底区段表 `joint_guarantee_period`

```sql
CREATE TABLE `joint_guarantee_period` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',

  -- 区段信息
  `period_year` int NOT NULL COMMENT '年度（如2024）',
  `period_type` varchar(20) DEFAULT 'YEAR' COMMENT '区段类型：YEAR年度/QUARTER季度',
  `period_index` int DEFAULT 1 COMMENT '区段序号（第几年/第几季度）',
  `start_date` date NOT NULL COMMENT '开始日期',
  `end_date` date NOT NULL COMMENT '结束日期',

  -- 保底配置
  `monthly_guarantee_sales` decimal(12,2) DEFAULT 0.00 COMMENT '月保底销售额',
  `guarantee_commission_rate` decimal(5,2) DEFAULT 0.00 COMMENT '保底扣率（%）',
  `monthly_target_sales` decimal(12,2) DEFAULT 0.00 COMMENT '月目标销售额',
  `target_commission_rate` decimal(5,2) DEFAULT 0.00 COMMENT '目标扣率（%）',

  -- 汇总
  `total_guarantee_sales` decimal(12,2) DEFAULT 0.00 COMMENT '总保底销售额',
  `total_target_sales` decimal(12,2) DEFAULT 0.00 COMMENT '总目标销售额',

  -- 清算配置
  `settlement_type` varchar(20) DEFAULT 'INTERVAL' COMMENT '清算方式：INTERVAL区间清算/ACCUMULATED累计清算',
  `is_interval_settlement` tinyint DEFAULT 0 COMMENT '是否区间清算：0否1是',
  `is_accumulated_settlement` tinyint DEFAULT 0 COMMENT '是否累计清算：0否1是',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_period_year` (`period_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营保底区段表';
```

### 3.4 保底月度分解表 `joint_guarantee_monthly`

```sql
CREATE TABLE `joint_guarantee_monthly` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `period_id` bigint NOT NULL COMMENT '区段ID',

  -- 月份信息
  `year_month` varchar(7) NOT NULL COMMENT '年月（YYYY-MM）',
  `year` int NOT NULL COMMENT '年度',
  `month` int NOT NULL COMMENT '月份',

  -- 保底配置
  `guarantee_sales` decimal(12,2) DEFAULT 0.00 COMMENT '保底销售额',
  `target_sales` decimal(12,2) DEFAULT 0.00 COMMENT '目标销售额',

  -- 清算标记
  `is_interval_settlement` tinyint DEFAULT 0 COMMENT '是否区间清算点',
  `is_accumulated_settlement` tinyint DEFAULT 0 COMMENT '是否累计清算点',

  -- 实际数据（从POS同步）
  `actual_sales` decimal(12,2) DEFAULT NULL COMMENT '实际销售额',
  `actual_commission` decimal(12,2) DEFAULT NULL COMMENT '实际分成金额',
  `sales_sync_time` datetime DEFAULT NULL COMMENT '销售数据同步时间',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_month` (`contract_id`, `year_month`),
  KEY `idx_period_id` (`period_id`),
  KEY `idx_year_month` (`year_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营保底月度分解表';
```

### 3.5 扣率设置表 `joint_commission_rate`

```sql
CREATE TABLE `joint_commission_rate` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',

  -- 扣率配置（用户自定义）
  `rate_name` varchar(50) NOT NULL COMMENT '扣率名称（如：扣率1-主品牌、扣率2-副品牌、扣率3-促销品）',
  `rate_group` int DEFAULT 1 COMMENT '扣率分组（用于关联同一扣率的不同阶梯）',

  -- 适用范围
  `applicable_stage` varchar(100) DEFAULT '全部阶段' COMMENT '适用阶段（全部阶段 / 第1年 (2024-01-01~2024-12-31) / ...）',

  -- 阶梯金额
  `tier_amount` varchar(50) NOT NULL COMMENT '阶梯金额描述（≤50万、>50万、全额）',
  `tier_index` int DEFAULT 1 COMMENT '阶梯序号（同一rate_name内的排序）',

  -- 扣率
  `commission_rate` decimal(5,2) NOT NULL COMMENT '扣率（%）',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_contract_name` (`contract_id`, `rate_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营扣率设置表（用户自定义扣率名称）';
```

### 3.6 支付方式手续费表 `joint_payment_fee`

```sql
CREATE TABLE `joint_payment_fee` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',

  -- 支付方式
  `payment_method` varchar(20) NOT NULL COMMENT '支付方式：WECHAT微信/ALIPAY支付宝/BANK银行卡/CASH现金',
  `fee_rate` decimal(5,2) NOT NULL DEFAULT 0.00 COMMENT '手续费率（%）',
  `fee_bearer` varchar(20) DEFAULT 'MERCHANT' COMMENT '承担方：MERCHANT商户/MALL商场',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_method` (`contract_id`, `payment_method`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营支付方式手续费表';
```

### 3.7 联营结算单表 `joint_settlement`

```sql
CREATE TABLE `joint_settlement` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `settlement_no` varchar(32) NOT NULL COMMENT '结算单号',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `merchant_id` bigint NOT NULL COMMENT '商户ID',
  `shop_id` bigint NOT NULL COMMENT '铺位ID',

  -- 结算周期
  `settlement_month` varchar(7) NOT NULL COMMENT '结算月份（YYYY-MM）',
  `settlement_start_date` date NOT NULL COMMENT '结算开始日期',
  `settlement_end_date` date NOT NULL COMMENT '结算结束日期',

  -- 销售数据
  `total_sales` decimal(12,2) NOT NULL DEFAULT 0.00 COMMENT '总销售额',
  `cash_sales` decimal(12,2) DEFAULT 0.00 COMMENT '现金销售',
  `wechat_sales` decimal(12,2) DEFAULT 0.00 COMMENT '微信销售',
  `alipay_sales` decimal(12,2) DEFAULT 0.00 COMMENT '支付宝销售',
  `bank_sales` decimal(12,2) DEFAULT 0.00 COMMENT '银行卡销售',

  -- 保底计算
  `guarantee_sales` decimal(12,2) DEFAULT 0.00 COMMENT '保底销售额',
  `is_guarantee_met` tinyint DEFAULT 1 COMMENT '是否达成保底',
  `sales_shortfall` decimal(12,2) DEFAULT 0.00 COMMENT '销售差额（未达标时）',

  -- 分成计算
  `guarantee_commission` decimal(12,2) DEFAULT 0.00 COMMENT '保底分成金额',
  `excess_sales` decimal(12,2) DEFAULT 0.00 COMMENT '超额销售',
  `excess_commission_rate` decimal(5,2) DEFAULT 0.00 COMMENT '超额扣率',
  `excess_commission` decimal(12,2) DEFAULT 0.00 COMMENT '超额分成',
  `total_commission` decimal(12,2) DEFAULT 0.00 COMMENT '总分成金额',

  -- 手续费
  `payment_fee` decimal(12,2) DEFAULT 0.00 COMMENT '支付手续费合计',
  `wechat_fee` decimal(12,2) DEFAULT 0.00 COMMENT '微信手续费',
  `alipay_fee` decimal(12,2) DEFAULT 0.00 COMMENT '支付宝手续费',
  `bank_fee` decimal(12,2) DEFAULT 0.00 COMMENT '银行卡手续费',

  -- 应付金额
  `payable_amount` decimal(12,2) DEFAULT 0.00 COMMENT '应付商户金额（分成-手续费）',

  -- 清算
  `is_settlement` tinyint DEFAULT 0 COMMENT '是否清算单',
  `settlement_type` varchar(20) DEFAULT NULL COMMENT '清算类型：INTERVAL区间/ACCUMULATED累计',
  `settlement_adjustment` decimal(12,2) DEFAULT 0.00 COMMENT '清算调整金额',

  -- 状态
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT草稿/CONFIRMED已确认/PAID已支付',
  `payment_time` datetime DEFAULT NULL COMMENT '支付时间',
  `payment_voucher` varchar(255) DEFAULT NULL COMMENT '支付凭证',

  -- 审计
  `remark` text COMMENT '备注',
  `deleted` tinyint DEFAULT 0,
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settlement_no` (`settlement_no`),
  UNIQUE KEY `uk_contract_month` (`contract_id`, `settlement_month`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_settlement_month` (`settlement_month`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营结算单表';
```

### 3.7 保证金与预付款（复用现有表）

**保证金**：复用 `merchant_deposit` 表，新增 `sourceType = 'JOINT'` 标识联营合同保证金
**预付款**：复用 `merchant_prepayment` 表，新增 `contract_type = 'JOINT'` 标识联营合同预付款

---

## 四、界面设计

### 4.1 联营合同列表页

参照现有租赁合同列表页，主要字段：
- 合同编号、商户名称、品牌、铺位
- 合同期限、结算模式、状态
- 操作：查看、编辑、续签、变更、终止

### 4.2 联营合同创建/编辑页

#### Tab 1: 基本信息
- 合同编号（自动生成/手工输入）
- 商户选择
- 品牌选择
- **铺位选择（多选，支持关联多个铺位）**
- 合同期限（开始日期、结束日期）
- 签订日期
- 结算模式（单选）
- 默认扣率（纯扣点模式时显示）
- 每月结算日

#### Tab 2: 结算标准（核心）
包含：结算规则设置 + 时间段分解 + 月度分解 + 阶梯扣率

#### Tab 2: 结算标准（核心）
**参考界面布局**：

```
┌─────────────────────────────────────────────────────────────┐
│  结算规则设置                                                │
├─────────────────────────────────────────────────────────────┤
│  □ 保底销售    □ 目标销售    □ 考核运营费    □ 阶梯式        │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│  时间段分解                                                  │
├──────┬────────────┬────────────┬─────────┬─────────┬───────┤
│ 年度 │ 开始日期    │ 结束日期    │ 月保底  │ 保底扣率│ 月目标│
├──────┼────────────┼────────────┼─────────┼─────────┼───────┤
│ 第1年│ 2024-01-01 │ 2024-12-31 │ 100,000 │ 15.00%  │150,000│
│ 第2年│ 2025-01-01 │ 2025-12-31 │ 120,000 │ 15.00%  │180,000│
├──────┴────────────┴────────────┴─────────┴─────────┴───────┤
│  [ + 添加年度 ]  [ 自动分解到月度 ]                          │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│  保底分解（月度明细）                                         │
├────────┬──────────┬──────────┬──────────┬──────────┬───────┤
│ 年月   │ 保底销售  │ 目标销售  │ 区间清算  │ 累计清算  │ 操作  │
├────────┼──────────┼──────────┼──────────┼──────────┼───────┤
│2024-01 │ 100,000  │ 150,000  │ □        │ □        │ 编辑  │
│2024-02 │ 100,000  │ 150,000  │ □        │ □        │ 编辑  │
│...     │ ...      │ ...      │ ...      │ ...      │ ...   │
│2024-12 │ 100,000  │ 150,000  │ ☑        │ □        │ 编辑  │
└────────┴──────────┴──────────┴──────────┴──────────┴───────┘

┌─────────────────────────────────────────────────────────────┐
│  阶梯扣率设置（勾选"阶梯式"后显示）                           │
├─────────┬─────────────┬─────────────┬───────────┬──────────┤
│ 阶梯序号│ 起始销售额   │ 结束销售额   │ 扣率(%)   │ 操作     │
├─────────┼─────────────┼─────────────┼───────────┼──────────┤
│ 1       │ 0           │ 500,000     │ 12.00     │ 删除     │
│ 2       │ 500,000     │ 1,000,000   │ 10.00     │ 删除     │
│ 3       │ 1,000,000   │ -           │ 8.00      │ 删除     │
├─────────┴─────────────┴─────────────┴───────────┴──────────┤
│  [ + 添加阶梯 ]                                             │
└─────────────────────────────────────────────────────────────┘
```

#### Tab 3: 收费信息
```
┌─────────────────────────────────────────────────────────────┐
│  保证金                                                      │
├─────────────────────────────────────────────────────────────┤
│  保证金金额：[____________]  状态：[待收/已收/已退]           │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│  支付方式手续费                                              │
├────────────┬──────────┬──────────┬──────────────────────────┤
│ 支付方式    │ 手续费率  │ 承担方    │ 操作                     │
├────────────┼──────────┼──────────┼──────────────────────────┤
│ 微信支付    │ 0.60%    │ 商户承担  │ 删除                     │
│ 支付宝      │ 0.60%    │ 商户承担  │ 删除                     │
│ 银行卡      │ 0.80%    │ 商户承担  │ 删除                     │
├────────────┴──────────┴──────────┴──────────────────────────┤
│  [ + 添加支付方式 ]                                         │
└─────────────────────────────────────────────────────────────┘
```

### 4.3 结算单页面

#### 结算单列表
- 月份、商户、铺位
- 销售额、保底、是否达标
- 应付金额、状态

#### 结算单详情
- 销售明细（按支付方式）
- 保底/目标对比
- 分成计算明细
- 手续费扣除明细
- 清算调整

---

## 五、销售数据管理

### 5.1 一期方案：手动录入

在结算管理页面提供销售数据录入功能：

```
┌─────────────────────────────────────────────────────────────┐
│  销售数据录入 - 2024年01月                                    │
├─────────────────────────────────────────────────────────────┤
│  商户：XXX品牌         铺位：A-101                           │
├────────────┬──────────────────────────────────┬─────────────┤
│  支付方式   │  销售金额                         │ 备注        │
├────────────┼──────────────────────────────────┼─────────────┤
│  现金       │  [__________]                    │             │
│  微信支付   │  [__________]                    │             │
│  支付宝     │  [__________]                    │             │
│  银行卡     │  [__________]                    │             │
├────────────┴──────────────────────────────────┴─────────────┤
│  合计：¥ XXX,XXX.XX                                         │
│                      [ 取消 ]  [ 保存 ]                     │
└─────────────────────────────────────────────────────────────┘
```

### 5.2 数据存储

销售数据保存到 `joint_guarantee_monthly` 表：
- `actual_sales` - 总销售额
- `sales_sync_time` - 录入时间

结算单生成时从此表读取数据。

### 5.3 后续扩展

预留 `JointSalesSyncService` 接口，待POS系统对接后实现自动同步：
```java
public interface JointSalesSyncService {
    void syncMonthlySales(String yearMonth);
}
```

---

## 六、工作流审批集成

### 6.1 审批节点

| 业务场景 | 审批流程 |
|---------|---------|
| 联营合同创建 | 招商经理 → 营运经理 → 财务经理 → 总经理 |
| 联营合同续签 | 招商经理 → 营运经理 → 财务经理 |
| 联营合同变更 | 招商经理 → 财务经理 |
| 预付款申请 | 招商经理 → 财务经理 |

### 6.2 通知模板

在 `NotificationTemplateRegistry` 中新增：
- `JOINT_CONTRACT_SUBMITTED` - 提交审批
- `JOINT_CONTRACT_APPROVED` - 审批通过
- `JOINT_CONTRACT_REJECTED` - 审批驳回

---

## 七、开发任务拆解

### 阶段1：基础框架（2天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T1.1 创建数据库表 | 2h | - |
| T1.2 创建Entity/DTO/VO | 2h | T1.1 |
| T1.3 创建Mapper | 1h | T1.2 |
| T1.4 创建Service接口 | 1h | T1.2 |

### 阶段2：后端核心（3天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T2.1 合同CRUD基础 | 4h | T1.4 |
| T2.2 保底区段管理 | 4h | T2.1 |
| T2.3 月度分解计算 | 3h | T2.2 |
| T2.4 阶梯扣率计算 | 3h | T2.1 |
| T2.5 Controller + @Log | 2h | T2.1-T2.4 |

### 阶段3：结算模块（3天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T3.1 销售数据录入Service | 2h | T2.5 |
| T3.2 月度结算单生成 | 6h | T3.1 |
| T3.3 清算计算逻辑 | 4h | T3.2 |
| T3.4 结算单Controller | 2h | T3.2-T3.3 |

### 阶段4：前端开发（4天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T4.1 合同列表页 | 3h | T2.5 |
| T4.2 基本信息Tab | 3h | T4.1 |
| T4.3 结算标准Tab（核心） | 6h | T4.2 |
| T4.4 阶梯扣率Tab | 2h | T4.2 |
| T4.5 收费信息Tab | 2h | T4.2 |
| T4.6 结算单列表/详情 | 4h | T3.4 |

### 阶段5：审批集成（1.5天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T5.1 工作流配置（复用租赁合同流程） | 1h | T2.5 |
| T5.2 通知模板注册 | 1h | T5.1 |
| T5.3 审批状态流转 | 3h | T5.1 |

### 阶段6：测试验收（1.5天）
| 任务 | 工时 | 依赖 |
|------|------|------|
| T6.1 单元测试 | 3h | T3.4 |
| T6.2 接口测试 | 2h | T3.4 |
| T6.3 前端测试 | 3h | T4.6 |
| T6.4 集成测试 | 2h | T5.3 |

**总工时估算**：约 14 天

---

## 八、验收标准

### 8.1 功能验收
- [ ] 联营合同可正常创建、编辑、删除
- [ ] 保底区段配置正确保存和展示
- [ ] 月度分解数据准确
- [ ] 阶梯扣率计算逻辑正确
- [ ] 销售数据可手动录入
- [ ] 结算单生成逻辑正确
- [ ] 清算逻辑正确（多退少补）
- [ ] 审批流程正常流转
- [ ] 通知正常发送

### 8.2 代码质量
- [ ] 所有写操作已加 `@Log` 注解
- [ ] Service 层测试覆盖率 ≥ 80%
- [ ] 前端组件遵循项目规范
- [ ] 无前端常见问题（z-index、图标、空值等）

### 8.3 文档完备
- [ ] API 接口文档（Swagger）
- [ ] 操作手册
- [ ] 数据库设计文档

---

## 九、风险与应对

| 风险 | 影响 | 应对措施 |
|------|------|---------|
| 清算逻辑复杂度 | 中 | 充分测试边界条件，预留调试日志 |
| 性能问题（大数据量） | 低 | 结算单按月分表，历史数据归档 |
| 手工录入数据错误 | 中 | 提供数据校验，录入后需确认 |

---

## 十、待确认事项

~~1. **报表需求**：是否需要联营销售/结算报表？~~ → 暂不开发
~~2. **多商户多铺位**：一个联营合同是否支持多个铺位？~~ → 支持，需要合同-铺位关联表
~~3. **保证金转租赁**：联营保证金到期后是否可转为租赁保证金？~~ → 统一使用 merchant_deposit 表

---

## 十一、最终确认

| 事项 | 确认结果 |
|------|---------|
| POS数据同步 | 手动录入，后续扩展 |
| 审批工作流 | 复用租赁合同流程 |
| 历史数据迁移 | 无 |
| 报表需求 | 暂不开发 |
| 多铺位支持 | 是，新增合同-铺位关联表 |
| 保证金管理 | 复用 merchant_deposit 表 |

---

**文档状态**：✅ 已确认，进入架构设计阶段
