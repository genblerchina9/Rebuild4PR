# 合同签约页面优化 - 问题分析与改造方案

> 创建时间：2026-02-14
> 状态：需求收集中

---

## 一、当前问题汇总

### 1.1 基础信息区块问题

| 序号 | 字段 | 当前实现 | 问题描述 | 优先级 |
|------|------|----------|----------|--------|
| 1 | 签约部门 | `el-input` 文本输入 | 应为下拉选择，根据登录用户所属门店/组织取数 | P0 |
| 2 | 招商人员 | `el-input` 文本输入 | 应为下拉选择系统用户，非手工录入 | P0 |
| 3 | 签约公司 | `el-input` 文本输入 | 应支持多选；且缺少基础数据维护（购物中心经营主体） | P1 |
| 4 | 铺位 | `el-select` 单选 | 应支持多选，多铺位面积自动合计 | P1 |
| 5 | 品牌 | `el-select` 单选 | 应支持多选，且允许指定一个主品牌 | P1 |

### 1.2 问题详细说明

#### 问题1：签约部门
- **文件位置**: `frontend/src/views/merchant/contract/components/BasicInfo.vue:17-19`
- **当前代码**:
  ```vue
  <el-input v-model="formData.deptName" :disabled="!isEditing" />
  ```
- **期望行为**:
  - 下拉选择组织/部门
  - 根据登录用户所属组织过滤可选范围
  - 门店用户只能看到本门店及下级部门
  - 总部用户可看到所有门店/部门
- **可复用API**: `getOrganizationList` / `getOrgsByLevel` (`frontend/src/api/organization.js`)
- **数据库字段**: `dept_id` (Long), `dept_name` (非DB字段)

#### 问题2：招商人员
- **文件位置**: `frontend/src/views/merchant/contract/components/BasicInfo.vue:22-24`
- **当前代码**:
  ```vue
  <el-input v-model="formData.signPerson" :disabled="!isEditing" />
  ```
- **期望行为**:
  - 下拉选择系统用户
  - 可按部门/组织筛选用户
  - 保存用户ID而非姓名
- **可复用API**: `userApi.getUserList` (`frontend/src/api/system/user.js`)
- **数据库字段**: `sign_person` (String) - 需改为 `sign_person_id` (Long)

#### 问题3：签约公司
- **文件位置**: `frontend/src/views/merchant/contract/components/BasicInfo.vue:71-73`
- **当前代码**:
  ```vue
  <el-input v-model="formData.signCompany" :disabled="!isEditing" />
  ```
- **期望行为**:
  - 多选组件
  - 数据来源：购物中心的签约经营主体（需新建基础表）
  - 一个购物中心可能有多个经营主体（如：XX商业管理公司、XX物业管理公司）
- **缺失内容**:
  - 数据库表：`contract_company`（签约公司/经营主体表）
  - 后端：Entity, Mapper, Service, Controller
  - 前端：基础数据维护页面
- **数据库字段**: `sign_company` (String) - 需改为 `sign_company_ids` (JSON)

#### 问题4：铺位
- **文件位置**: `frontend/src/views/merchant/contract/components/BasicInfo.vue:81-96`
- **当前代码**:
  ```vue
  <el-select v-model="formData.assetId" ... >  <!-- 单选 -->
  ```
- **期望行为**:
  - 多选组件
  - 选择多个铺位后，自动计算总面积
  - 显示已选铺位的面积明细
- **可复用API**: `getShopList` (`frontend/src/api/asset/shop.js`)
- **数据库字段**: `asset_id` (Long) - 需改为 `asset_ids` (JSON) 或关联表

#### 问题5：品牌
- **文件位置**: `frontend/src/views/merchant/contract/components/BasicInfo.vue:51-67`
- **当前代码**:
  ```vue
  <el-select v-model="formData.brandId" ... >  <!-- 单选 -->
  ```
- **期望行为**:
  - 多选组件
  - 可指定一个品牌为"主品牌"
  - 主品牌用于统计和展示优先级
- **可复用API**: `/merchant/brand/list`
- **数据库字段**: `brand_id` (Long) - 需改为 `brand_ids` (JSON含主品牌标识) 或关联表

---

## 二、数据库改造方案

### 2.1 新建表：签约公司表

```sql
-- 签约公司/经营主体表
CREATE TABLE contract_company (
    id BIGINT NOT NULL COMMENT '公司ID',
    org_id BIGINT NOT NULL COMMENT '所属组织ID',
    company_name VARCHAR(100) NOT NULL COMMENT '公司名称',
    company_code VARCHAR(50) COMMENT '公司编码',
    credit_code VARCHAR(50) COMMENT '统一社会信用代码',
    legal_person VARCHAR(50) COMMENT '法人代表',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    address VARCHAR(200) COMMENT '公司地址',
    bank_name VARCHAR(100) COMMENT '开户银行',
    bank_account VARCHAR(50) COMMENT '银行账号',
    status TINYINT DEFAULT 1 COMMENT '状态：1启用 0禁用',
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark TEXT,
    PRIMARY KEY (id),
    KEY idx_org_id (org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='签约公司/经营主体表';
```

### 2.2 合同表字段改造

```sql
-- 方案A：使用JSON字段（推荐，改动较小）
ALTER TABLE merchant_contract
    ADD COLUMN sign_person_id BIGINT COMMENT '招商人员ID',
    ADD COLUMN sign_company_ids JSON COMMENT '签约公司ID列表',
    ADD COLUMN asset_ids JSON COMMENT '铺位ID列表',
    ADD COLUMN brand_ids JSON COMMENT '品牌ID列表(JSON含主品牌标识)',
    ADD COLUMN main_brand_id BIGINT COMMENT '主品牌ID';

-- brand_ids JSON格式示例：
-- [{"brandId": 123, "isMain": true}, {"brandId": 456, "isMain": false}]
```

```sql
-- 方案B：使用关联表（更规范，但改动较大）

-- 合同-铺位关联表
CREATE TABLE contract_asset (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    asset_id BIGINT NOT NULL COMMENT '铺位ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_contract_asset (contract_id, asset_id),
    KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同铺位关联表';

-- 合同-品牌关联表
CREATE TABLE contract_brand (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    brand_id BIGINT NOT NULL COMMENT '品牌ID',
    is_main TINYINT DEFAULT 0 COMMENT '是否主品牌',
    PRIMARY KEY (id),
    UNIQUE KEY uk_contract_brand (contract_id, brand_id),
    KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同品牌关联表';

-- 合同-签约公司关联表
CREATE TABLE contract_company_rel (
    id BIGINT NOT NULL,
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    company_id BIGINT NOT NULL COMMENT '签约公司ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_contract_company (contract_id, company_id),
    KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同签约公司关联表';
```

---

## 三、改造文件清单

### 3.1 后端新建文件

| 文件 | 说明 |
|------|------|
| `entity/ContractCompany.java` | 签约公司实体 |
| `mapper/ContractCompanyMapper.java` | Mapper接口 |
| `mapper/ContractCompanyMapper.xml` | SQL映射 |
| `service/IContractCompanyService.java` | Service接口 |
| `service/impl/ContractCompanyServiceImpl.java` | Service实现 |
| `controller/ContractCompanyController.java` | REST接口 |

### 3.2 后端修改文件

| 文件 | 改动内容 |
|------|----------|
| `entity/MerchantContract.java` | 新增多选相关字段 |
| `service/impl/MerchantContractServiceImpl.java` | 处理多选数据保存/查询 |
| `mapper/MerchantContractMapper.xml` | 新增字段映射 |

### 3.3 前端新建文件

| 文件 | 说明 |
|------|------|
| `views/merchant/contractCompany/index.vue` | 签约公司管理页面 |
| `api/merchant/contractCompany.js` | 签约公司API |

### 3.4 前端修改文件

| 文件 | 改动内容 |
|------|----------|
| `views/merchant/contract/components/BasicInfo.vue` | 字段组件改造 |
| `views/merchant/contract/index.vue` | 加载组织/用户数据 |

---

## 四、租金条款页签问题（重大改造）

> **注意**：此部分改动较大，涉及数据结构重构，需确认后再实施

### 4.1 问题汇总

| 序号 | 问题 | 当前实现 | 期望功能 | 复杂度 |
|------|------|----------|----------|--------|
| 1 | 合同期限分段 | 单一时间段+统一递增率 | 支持分段配置，每段可不同递增和结算规则 | ⭐⭐⭐⭐⭐ |
| 2 | 计租方式 | 3种（固定/扣点/保底取高） | 4种+，增加"固定+扣点"；支持日/月/年租金 | ⭐⭐⭐⭐ |
| 3 | 费用月度分解 | 无 | 所有费用按合同期限分解到每个月 | ⭐⭐⭐⭐⭐ |
| 4 | 费用项目配置 | 固定写死在页面 | 可预设费用项目，合同中选择；多种计费方式 | ⭐⭐⭐⭐⭐ |

### 4.2 问题详细分析

#### 问题1：合同期限分段配置

**当前实现**：
- 文件：`RentTerms.vue:122-148`
- 只有一个统一的年递增率 `annualIncreaseRate` 和递增周期 `increaseCycle`
- 无法实现不同年份不同递增率、不同结算规则

**期望功能**：
```
示例：签3年合同
├── 第1年：固定租金 100元/㎡/月，无递增
├── 第2年：固定租金 105元/㎡/月，递增5%
└── 第3年：扣点租金 8%，无保底

每年度可配置：
- 租金计算方式（可年度不同）
- 租金标准/扣点比例
- 递增方式（固定金额/百分比/不递增）
- 结算周期（月结/季结/半年结/年结）
```

**数据库改造**：
```sql
-- 合同期限分段表（新增）
CREATE TABLE contract_period (
    id BIGINT NOT NULL COMMENT '分段ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    period_index INT NOT NULL COMMENT '分段序号（1,2,3...）',
    period_name VARCHAR(50) COMMENT '分段名称（如：第一年度）',
    start_date DATE NOT NULL COMMENT '分段开始日期',
    end_date DATE NOT NULL COMMENT '分段结束日期',
    rent_calc_type VARCHAR(32) COMMENT '租金计算类型',
    rent_standard DECIMAL(12,2) COMMENT '租金标准',
    rent_unit VARCHAR(20) COMMENT '租金单位(YEAR/MONTH/DAY/SQM_MONTH/SQM_DAY)',
    commission_rate DECIMAL(5,2) COMMENT '扣点比例%',
    guaranteed_amount DECIMAL(12,2) COMMENT '保底金额',
    increase_type VARCHAR(20) COMMENT '递增类型(NONE/FIXED/PERCENT)',
    increase_value DECIMAL(10,2) COMMENT '递增值',
    settlement_cycle VARCHAR(20) COMMENT '结算周期(MONTHLY/QUARTERLY/SEMI_ANNUAL/YEARLY)',
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark TEXT,
    PRIMARY KEY (id),
    KEY idx_contract_id (contract_id),
    UNIQUE KEY uk_contract_period (contract_id, period_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同期限分段表';
```

---

#### 问题2：计租方式扩展

**当前实现**：
- 文件：`RentTerms.vue:8-18`
- 只有3种选项：
  - `FIXED` - 固定租金
  - `COMMISSION` - 扣点租金
  - `GUARANTEED_HIGHER` - 保底+扣点取高

**期望功能**：
| 计租方式 | 说明 | 计算公式 |
|----------|------|----------|
| FIXED | 固定租金 | 月租金 = 单价 × 面积 |
| COMMISSION | 纯扣点 | 月租金 = 销售额 × 扣点% |
| FIXED_PLUS_COMMISSION | 固定+扣点 | 月租金 = 固定租金 + (销售额 × 扣点%) |
| GUARANTEED_HIGHER | 保底+扣点取高 | 月租金 = MAX(保底金额, 销售额 × 扣点%) |
| GUARANTEED_LOWER | 保底+扣点取低 | 月租金 = MIN(保底金额, 销售额 × 扣点%) |

**租金计算维度**：
| 维度 | 说明 | 示例 |
|------|------|------|
| 日租金 | 每天每平米 | 3.5元/㎡/天 |
| 月租金 | 每月每平米 | 100元/㎡/月 |
| 年租金 | 每年每平米 | 1200元/㎡/年 |
| 月固定 | 每月固定金额 | 10000元/月 |
| 年固定 | 每年固定金额 | 120000元/年 |

---

#### 问题3：费用月度分解

**当前实现**：
- 无月度分解功能

**期望功能**：
```
根据合同期限（如2024-01-01 至 2026-12-31，共36个月）

自动生成月度费用分解表：
┌──────────┬────────┬──────────┬──────────┬─────────┬─────────┐
│ 月份     │ 租金   │ 物业费   │ 推广费   │ 免租标记│ 合计    │
├──────────┼────────┼──────────┼──────────┼─────────┼─────────┤
│ 2024-01  │ 0      │ 500      │ 200      │ 免租    │ 700     │
│ 2024-02  │ 0      │ 500      │ 200      │ 免租    │ 700     │
│ 2024-03  │ 10000  │ 500      │ 200      │ -       │ 10700   │
│ ...      │ ...    │ ...      │ ...      │ ...     │ ...     │
│ 2025-03  │ 10500  │ 525      │ 210      │ 递增5%  │ 11235   │
│ ...      │ ...    │ ...      │ ...      │ ...     │ ...     │
└──────────┴────────┴──────────┴──────────┴─────────┴─────────┘

支持：
- 免租期标记（免租期内的费用项可配置哪些免、哪些不免）
- 递增自动计算
- 不满月按天折算
- 导出Excel
```

**数据库改造**：
```sql
-- 合同月度费用分解表（新增）
CREATE TABLE contract_monthly_fee (
    id BIGINT NOT NULL COMMENT 'ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    year_month VARCHAR(7) NOT NULL COMMENT '年月(YYYY-MM)',
    fee_item_id BIGINT COMMENT '费用项目ID',
    fee_item_name VARCHAR(50) COMMENT '费用项目名称',
    original_amount DECIMAL(12,2) COMMENT '原始金额',
    discount_rate DECIMAL(5,2) DEFAULT 100 COMMENT '折扣率%',
    actual_amount DECIMAL(12,2) COMMENT '实际金额',
    is_free TINYINT DEFAULT 0 COMMENT '是否免租期内',
    is_increase_applied TINYINT DEFAULT 0 COMMENT '是否已应用递增',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态(PENDING/PAID/OVERDUE)',
    paid_amount DECIMAL(12,2) DEFAULT 0 COMMENT '已付金额',
    paid_time DATETIME COMMENT '付款时间',
    remark VARCHAR(500) COMMENT '备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_contract_month (contract_id, year_month),
    KEY idx_contract_fee (contract_id, fee_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同月度费用分解表';
```

---

#### 问题4：费用项目灵活配置

**当前实现**：
- 文件：`RentTerms.vue:66-90`
- 费用项目写死在页面：
  - `standardRent` - 标准租金（元/㎡/月）
  - `managementFee` - 物业管理费（元/㎡/月）
  - `promotionFund` - 推广费（元/月）
  - `depositAmount` - 保证金（元）

**期望功能**：
1. **费用项目预设表** - 可预先配置各种费用项
2. **费用计费方式** - 多种计费模式
3. **合同关联费用项** - 合同选择需要的费用项

**费用计费方式**：
| 计费方式 | 说明 | 计算公式 |
|----------|------|----------|
| FIXED_MONTHLY | 月固定金额 | 每月固定N元 |
| FIXED_YEARLY | 年固定金额 | 每年固定N元 |
| DAILY | 按天计费 | 金额 ÷ 当月天数 × 实际天数 |
| SQM_DAILY | 每天每平米 | 单价 × 面积 × 天数 |
| SQM_MONTHLY | 每月每平米 | 单价 × 面积 |
| SALES_PERCENT | 销售额比例 | 销售额 × 比例% |
| RENT_PERCENT | 租金比例 | 租金 × 比例% |

**数据库改造**：
```sql
-- 费用项目基础表（新增）
CREATE TABLE base_fee_item (
    id BIGINT NOT NULL COMMENT '费用项目ID',
    item_code VARCHAR(32) COMMENT '费用编码',
    item_name VARCHAR(50) NOT NULL COMMENT '费用名称',
    item_category VARCHAR(32) COMMENT '费用类别(RENT/PROPERTY/UTILITY/OTHER)',
    calc_type VARCHAR(32) NOT NULL COMMENT '计费方式',
    default_value DECIMAL(12,2) COMMENT '默认值',
    unit VARCHAR(20) COMMENT '单位(元/%/元/㎡)',
    is_system TINYINT DEFAULT 0 COMMENT '是否系统内置',
    is_required TINYINT DEFAULT 0 COMMENT '是否必填',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    PRIMARY KEY (id),
    UNIQUE KEY uk_item_code (item_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用项目基础表';

-- 合同费用项关联表（新增）
CREATE TABLE contract_fee_item (
    id BIGINT NOT NULL COMMENT 'ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    fee_item_id BIGINT NOT NULL COMMENT '费用项目ID',
    fee_item_name VARCHAR(50) COMMENT '费用名称(冗余)',
    calc_type VARCHAR(32) COMMENT '计费方式',
    calc_value DECIMAL(12,2) COMMENT '计费值',
    unit VARCHAR(20) COMMENT '单位',
    start_date DATE COMMENT '生效开始日期',
    end_date DATE COMMENT '生效结束日期',
    is_increase_enabled TINYINT DEFAULT 0 COMMENT '是否参与递增',
    increase_type VARCHAR(20) COMMENT '递增类型',
    increase_value DECIMAL(10,2) COMMENT '递增值',
    sort_order INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    PRIMARY KEY (id),
    KEY idx_contract_id (contract_id),
    KEY idx_fee_item_id (fee_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同费用项关联表';
```

---

#### 问题5：多段免租期配置（补充需求）

**当前实现**：
- 文件：`RentTerms.vue:96-121`
- 只有一个免租期月数字段 `rentFreePeriod`
- 只有一个经营免租期月数字段 `operationFreePeriod`
- 无法配置具体免租日期段

**期望功能**：
```
示例：合同3年，每年免租1个月

免租段配置：
┌───┬─────────────┬─────────────┬──────────────────────────┬──────────┐
│ # │ 开始日期    │ 结束日期    │ 豁免费用项               │ 免租金额 │
├───┼─────────────┼─────────────┼──────────────────────────┼──────────┤
│ 1 │ 2024-01-01  │ 2024-01-31  │ ☑租金 ☑物业费 ☐推广费   │ 10,500   │
│ 2 │ 2025-01-01  │ 2025-01-31  │ ☑租金 ☑物业费 ☐推广费   │ 11,025   │
│ 3 │ 2026-01-01  │ 2026-01-31  │ ☑租金 ☑物业费 ☐推广费   │ 11,576   │
│ 4 │ 2024-02-01  │ 2024-02-15  │ ☐租金 ☐物业费 ☑推广费   │ 250      │
└───┴─────────────┴─────────────┴──────────────────────────┴──────────┘

功能要求：
1. 支持任意时间段免租（不限于整月）
2. 每段免租可独立配置豁免哪些费用项
3. 免租金额自动计算并显示
4. 不满月按天折算
5. 免租信息自动反映到月度分解表中
```

**数据库改造**：
```sql
-- 合同免租段配置表（新增）
CREATE TABLE contract_free_period (
    id BIGINT NOT NULL COMMENT '免租段ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    period_name VARCHAR(50) COMMENT '免租段名称（如：装修免租期、首年免租）',
    start_date DATE NOT NULL COMMENT '免租开始日期',
    end_date DATE NOT NULL COMMENT '免租结束日期',
    free_days INT COMMENT '免租天数（自动计算）',
    free_fee_items JSON COMMENT '豁免费用项ID列表，如[1,2,3]',
    free_amount DECIMAL(12,2) COMMENT '免租金额（自动计算）',
    free_reason VARCHAR(100) COMMENT '免租原因',
    sort_order INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    PRIMARY KEY (id),
    KEY idx_contract_id (contract_id),
    KEY idx_date_range (contract_id, start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同免租段配置表';
```

---

#### 问题6：付款方式灵活配置（补充需求）

**当前实现**：
- 文件：`RentTerms.vue:181-194`
- 固定4种付款方式：月付、季付、半年付、年付
- 无法自定义付款周期
- 无法设置付款截止日期

**期望功能**：
```
1. 付款方式可灵活配置（不限于4种）
2. 每种付款方式可设置：
   - 付款周期（每隔多久付一次）
   - 付款截止日（当月/当季的第几天前必须付款）
   - 是否启用滞纳金
   - 滞纳金计算规则

付款方式配置表：
┌────────────┬──────────┬────────────┬──────────┬──────────────┐
│ 付款方式   │ 周期(天) │ 付款截止日 │ 滞纳金   │ 滞纳金规则   │
├────────────┼──────────┼────────────┼──────────┼──────────────┤
│ 月付       │ 30       │ 当月10号   │ 启用     │ 0.05%/天     │
│ 季付       │ 90       │ 首月15号   │ 启用     │ 0.05%/天     │
│ 半年付     │ 180      │ 首月20号   │ 启用     │ 0.03%/天     │
│ 年付       │ 365      │ 首月25号   │ 启用     │ 0.03%/天     │
│ 双月付     │ 60       │ 首月10号   │ 启用     │ 0.05%/天     │
└────────────┴──────────┴────────────┴──────────┴──────────────┘

合同级别可覆盖默认配置：
- 选择付款方式后，可修改付款截止日
- 可单独设置该合同的滞纳金规则
```

**数据库改造**：
```sql
-- 付款方式基础表（新增）
CREATE TABLE base_payment_method (
    id BIGINT NOT NULL COMMENT '付款方式ID',
    method_code VARCHAR(32) COMMENT '编码',
    method_name VARCHAR(50) NOT NULL COMMENT '付款方式名称',
    cycle_days INT NOT NULL COMMENT '付款周期（天）',
    cycle_type VARCHAR(20) COMMENT '周期类型(MONTH/QUARTER/SEMI_ANNUAL/YEAR/CUSTOM)',
    default_due_day INT COMMENT '默认付款截止日（周期首月的第几天）',
    late_fee_enabled TINYINT DEFAULT 1 COMMENT '是否启用滞纳金',
    late_fee_type VARCHAR(20) COMMENT '滞纳金类型(FIXED/PERCENT_DAILY/PERCENT_ONCE)',
    late_fee_value DECIMAL(10,4) COMMENT '滞纳金值',
    late_fee_cap DECIMAL(10,2) COMMENT '滞纳金上限',
    grace_days INT DEFAULT 0 COMMENT '宽限期（天）',
    is_system TINYINT DEFAULT 0 COMMENT '是否系统内置',
    sort_order INT DEFAULT 0,
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    PRIMARY KEY (id),
    UNIQUE KEY uk_method_code (method_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='付款方式基础表';

-- 合同付款配置表（新增，覆盖默认配置）
CREATE TABLE contract_payment_config (
    id BIGINT NOT NULL COMMENT 'ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    payment_method_id BIGINT NOT NULL COMMENT '付款方式ID',
    custom_due_day INT COMMENT '自定义付款截止日（覆盖默认）',
    custom_late_fee_enabled TINYINT COMMENT '自定义滞纳金启用（覆盖默认）',
    custom_late_fee_type VARCHAR(20) COMMENT '自定义滞纳金类型',
    custom_late_fee_value DECIMAL(10,4) COMMENT '自定义滞纳金值',
    custom_grace_days INT COMMENT '自定义宽限期',
    apply_from_date DATE COMMENT '生效日期',
    status TINYINT DEFAULT 1,
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    PRIMARY KEY (id),
    KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同付款配置表';

-- 应收应付计划表（新增，根据付款方式自动生成）
CREATE TABLE contract_payment_plan (
    id BIGINT NOT NULL COMMENT 'ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    plan_date DATE NOT NULL COMMENT '计划日期（账单生成日）',
    due_date DATE NOT NULL COMMENT '应付截止日期',
    period_start DATE COMMENT '费用周期开始',
    period_end DATE COMMENT '费用周期结束',
    plan_amount DECIMAL(12,2) COMMENT '计划金额',
    paid_amount DECIMAL(12,2) DEFAULT 0 COMMENT '已付金额',
    late_fee_amount DECIMAL(12,2) DEFAULT 0 COMMENT '滞纳金',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态(PENDING/PAID/PARTIAL/OVERDUE)',
    paid_time DATETIME COMMENT '付款时间',
    overdue_days INT COMMENT '逾期天数',
    remark VARCHAR(500),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_contract_date (contract_id, plan_date),
    KEY idx_due_date (due_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收应付计划表';
```

**滞纳金计算规则**：
| 类型 | 说明 | 示例 |
|------|------|------|
| FIXED | 固定金额（一次性） | 逾期收100元 |
| PERCENT_DAILY | 每日百分比 | 逾期金额×0.05%×逾期天数 |
| PERCENT_ONCE | 一次性百分比 | 逾期金额×5% |

---

#### 问题7：费用项录入方式（补充说明）

**需求澄清**：
- 推广费不单独列示，作为普通费用项通过费用配置界面录入
- 所有费用项（租金、物业费、推广费、水电费等）统一使用费用项目选择组件
- 费用项可预设，合同中选择需要的费用项并填写金额/比例

**费用项目示例**：
| 费用编码 | 费用名称 | 费用类别 | 默认计费方式 | 是否必填 |
|----------|----------|----------|--------------|----------|
| RENT | 租金 | RENT | SQM_MONTHLY | ✓ |
| PROPERTY_FEE | 物业管理费 | PROPERTY | SQM_MONTHLY | ✓ |
| PROMOTION_FEE | 推广费 | OTHER | FIXED_MONTHLY | - |
| UTILITY_FEE | 水电费 | UTILITY | FIXED_MONTHLY | - |
| AIRCON_FEE | 空调费 | UTILITY | SQM_MONTHLY | - |
| PARKING_FEE | 停车费 | OTHER | FIXED_MONTHLY | - |
| DECORATION_DEPOSIT | 装修保证金 | DEPOSIT | FIXED_ONCE | - |
| RENT_DEPOSIT | 租金保证金 | DEPOSIT | FIXED_ONCE | - |

---

### 4.3 已有可复用资源

| 资源 | 说明 |
|------|------|
| `base_contract_subject` | 签约主体表（已存在），可用于签约公司 |
| `base_contract_template` | 合同模板表（已存在） |

---

## 六、改造文件清单（新增）

### 6.1 后端新建文件

| 文件 | 说明 |
|------|------|
| `entity/ContractPeriod.java` | 合同期限分段实体 |
| `entity/BaseFeeItem.java` | 费用项目基础实体 |
| `entity/ContractFeeItem.java` | 合同费用项关联实体 |
| `entity/ContractMonthlyFee.java` | 合同月度费用实体 |
| `mapper/*.java` | 对应Mapper接口 |
| `mapper/*.xml` | SQL映射文件 |
| `service/*.java` | Service接口和实现 |
| `controller/*.java` | REST接口 |

### 6.2 前端改造文件

| 文件 | 改动内容 |
|------|----------|
| `views/merchant/contract/components/RentTerms.vue` | 重构为分段配置+费用选择 |
| `views/merchant/contract/index.vue` | 新增月度分解Tab |
| 新增 `views/system/feeItem/index.vue` | 费用项目管理页面 |
| 新增 `views/merchant/contract/components/PeriodConfig.vue` | 期限分段配置组件 |
| 新增 `views/merchant/contract/components/FeeItemSelect.vue` | 费用项选择组件 |
| 新增 `views/merchant/contract/components/MonthlyFeeTable.vue` | 月度费用分解表 |

---

## 七、实施计划（更新）

### Phase 1: 基础信息改造（P0）
1. 签约部门 - 改为组织下拉选择
2. 招商人员 - 改为用户下拉选择

### Phase 2: 签约公司基础功能（P1）
1. 使用已有 `base_contract_subject` 表（需确认是否满足需求）
2. 合同表关联签约主体
3. 前端多选组件

### Phase 3: 多选功能改造（P1）
1. 铺位多选 + 面积合计
2. 品牌多选 + 主品牌指定

### Phase 4: 费用项目基础配置（P2 - 重大）
1. 创建 `base_fee_item` 费用项目基础表
2. 后端 CRUD + 前端管理页面
3. 预置系统常用费用项（租金、物业费、推广费等）

### Phase 5: 付款方式配置（P2 - 新增）
1. 创建 `base_payment_method` 付款方式基础表
2. 后端 CRUD + 前端管理页面
3. 预置系统默认付款方式（月付、季付等）

### Phase 6: 合同期限分段（P2 - 重大）
1. 创建 `contract_period` 表
2. 前端分段配置组件
3. 后端分段数据保存/查询

### Phase 7: 合同费用项配置（P2 - 重大）
1. 创建 `contract_fee_item` 表
2. 前端费用项选择组件（统一录入，不再单独列示推广费）
3. 与分段配置联动

### Phase 8: 多段免租期配置（P2 - 新增）
1. 创建 `contract_free_period` 表
2. 前端免租段配置弹窗
3. 免租金额自动计算
4. 与月度分解联动

### Phase 9: 合同付款配置（P2 - 新增）
1. 创建 `contract_payment_config` 表
2. 合同级别付款方式选择（可覆盖默认配置）
3. 滞纳金规则配置

### Phase 10: 费用月度分解（P3 - 重大）
1. 创建 `contract_monthly_fee` 表
2. 月度分解计算逻辑（含免租段处理）
3. 前端月度费用表展示
4. 导出Excel功能

### Phase 11: 应收应付计划（P3 - 新增）
1. 创建 `contract_payment_plan` 表
2. 根据付款方式自动生成收付计划
3. 滞纳金自动计算
4. 前端收付计划展示

---

## 七.1 新增数据库表汇总

| 表名 | 说明 | Phase |
|------|------|-------|
| `base_fee_item` | 费用项目基础表 | Phase 4 |
| `base_payment_method` | 付款方式基础表 | Phase 5 |
| `contract_period` | 合同期限分段表 | Phase 6 |
| `contract_fee_item` | 合同费用项关联表 | Phase 7 |
| `contract_free_period` | 合同免租段配置表 | Phase 8 |
| `contract_payment_config` | 合同付款配置表 | Phase 9 |
| `contract_monthly_fee` | 合同月度费用分解表 | Phase 10 |
| `contract_payment_plan` | 应收应付计划表 | Phase 11 |

---

## 八、界面设计草图（待确认）

### 8.1 租金条款页签新布局

```
┌─────────────────────────────────────────────────────────────────────┐
│ 【合同期限分段配置】                                    [+ 添加分段] │
├─────────────────────────────────────────────────────────────────────┤
│ ┌─────────────────────────────────────────────────────────────────┐ │
│ │ 第1年度  2024-01-01 ~ 2024-12-31                        [编辑] │ │
│ │ ┌───────────────────────────────────────────────────────────┐   │ │
│ │ │ 计租方式: [固定租金 ▼]  租金标准: [100] 元/㎡/月          │   │ │
│ │ │ 递增方式: [无递增 ▼]    结算周期: [月结 ▼]               │   │ │
│ │ └───────────────────────────────────────────────────────────┘   │ │
│ ├─────────────────────────────────────────────────────────────────┤ │
│ │ 第2年度  2025-01-01 ~ 2025-12-31                        [编辑] │ │
│ │ ┌───────────────────────────────────────────────────────────┐   │ │
│ │ │ 计租方式: [固定+扣点 ▼]  固定租金: [10000] 元/月          │   │ │
│ │ │ 扣点比例: [5] %           递增方式: [按比例 5% ▼]         │   │ │
│ │ └───────────────────────────────────────────────────────────┘   │ │
│ └─────────────────────────────────────────────────────────────────┘ │
├─────────────────────────────────────────────────────────────────────┤
│ 【费用项目配置】（统一录入，含租金/物业/推广等）        [+ 添加费用] │
├─────────────────────────────────────────────────────────────────────┤
│ ┌───────────┬──────────┬──────────┬─────────┬─────────┬──────────┐ │
│ │ 费用名称  │ 计费方式 │ 计费值   │ 单位    │ 参与递增│ 操作     │ │
│ ├───────────┼──────────┼──────────┼─────────┼─────────┼──────────┤ │
│ │ 租金      │ 每月每平米│ 100      │ 元/㎡/月│ ✓       │ [编辑删除]│ │
│ │ 物业费    │ 每月每平米│ 5        │ 元/㎡/月│ ✓       │ [编辑删除]│ │
│ │ 推广费    │ 月固定   │ 500      │ 元/月   │ -       │ [编辑删除]│ │
│ │ 保证金    │ 一次性   │ 30000    │ 元      │ -       │ [编辑删除]│ │
│ └───────────┴──────────┴──────────┴─────────┴─────────┴──────────┘ │
├─────────────────────────────────────────────────────────────────────┤
│ 【免租期配置】（支持多段）                              [+ 添加免租] │
├─────────────────────────────────────────────────────────────────────┤
│ ┌───┬─────────────┬─────────────┬────────────────────┬──────────┬──┐ │
│ │ # │ 开始日期    │ 结束日期    │ 豁免费用项         │ 免租金额 │操作│ │
│ ├───┼─────────────┼─────────────┼────────────────────┼──────────┼──┤ │
│ │ 1 │ 2024-01-01  │ 2024-01-31  │ 租金、物业费       │ 10,500   │[删]│ │
│ │ 2 │ 2025-01-01  │ 2025-01-31  │ 租金、物业费       │ 11,025   │[删]│ │
│ │ 3 │ 2026-01-01  │ 2026-01-15  │ 租金               │ 5,000    │[删]│ │
│ └───┴─────────────┴─────────────┴────────────────────┴──────────┴──┘ │
│ 免租金额合计: 26,525 元                                             │
├─────────────────────────────────────────────────────────────────────┤
│ 【付款方式配置】                                                    │
├─────────────────────────────────────────────────────────────────────┤
│ 付款方式: [月付 ▼]     付款截止日: [当月 10 ▼] 号                   │
│ 滞纳金: [☑ 启用]       滞纳金规则: [每日百分比 ▼] [0.05] %/天       │
│ 宽限期: [3] 天                                                      │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.2 免租段配置弹窗

```
┌─────────────────────────────────────────────────────────────────────┐
│ 添加免租段                                                    [×]  │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│   免租段名称: [装修免租期          ]                               │
│                                                                     │
│   开始日期:   [2024-01-01 📅]     结束日期: [2024-01-31 📅]        │
│                                                                     │
│   免租天数:   31 天（自动计算）                                     │
│                                                                     │
│   豁免费用项:                                                       │
│   ┌────────────────────────────────────────────────────────────┐   │
│   │ [☑] 租金        [☑] 物业管理费    [☐] 推广费              │   │
│   │ [☐] 水电费      [☐] 空调费        [☐] 停车费              │   │
│   └────────────────────────────────────────────────────────────┘   │
│                                                                     │
│   免租原因:   [装修期间免租                        ]               │
│                                                                     │
│   预计免租金额: 10,500 元（根据选中费用项自动计算）                 │
│                                                                     │
├─────────────────────────────────────────────────────────────────────┤
│                              [取消]        [确定]                   │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.3 付款方式管理页面（系统设置）

```
┌─────────────────────────────────────────────────────────────────────┐
│ 付款方式管理                                          [+ 新增方式] │
├─────────────────────────────────────────────────────────────────────┤
│ ┌────────┬──────────┬────────────┬──────────┬───────────┬─────────┐ │
│ │ 名称   │ 周期(天) │ 默认截止日 │ 滞纳金   │ 宽限期    │ 操作    │ │
│ ├────────┼──────────┼────────────┼──────────┼───────────┼─────────┤ │
│ │ 月付   │ 30       │ 当月10号   │ 0.05%/天 │ 3天       │ [编辑]  │ │
│ │ 季付   │ 90       │ 首月15号   │ 0.05%/天 │ 5天       │ [编辑]  │ │
│ │ 半年付 │ 180      │ 首月20号   │ 0.03%/天 │ 7天       │ [编辑]  │ │
│ │ 年付   │ 365      │ 首月25号   │ 0.03%/天 │ 10天      │ [编辑]  │ │
│ │ 双月付 │ 60       │ 首月10号   │ 0.05%/天 │ 3天       │ [编辑]  │ │
│ └────────┴──────────┴────────────┴──────────┴───────────┴─────────┘ │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.4 月度费用分解Tab（更新）

```
┌─────────────────────────────────────────────────────────────────────┐
│ 【月度费用分解】  [生成分解表] [导出Excel]                          │
├─────────────────────────────────────────────────────────────────────┤
│ ┌──────────┬────────┬──────────┬──────────┬─────────┬────────┬────┐ │
│ │ 月份     │ 租金   │ 物业费   │ 推广费   │ 状态    │ 合计   │备注│ │
│ ├──────────┼────────┼──────────┼──────────┼─────────┼────────┼────┤ │
│ │ 2024-01  │ 0 (免) │ 0 (免)   │ 500      │ 免租期  │ 500    │段1 │ │
│ │ 2024-02  │ 10000  │ 500      │ 500      │ 待收付  │ 11000  │    │ │
│ │ 2024-03  │ 10000  │ 500      │ 500      │ 待收付  │ 11000  │    │ │
│ │ ...      │ ...    │ ...      │ ...      │ ...     │ ...    │    │ │
│ │ 2025-01  │ 0 (免) │ 0 (免)   │ 500      │ 免租期  │ 500    │段2 │ │
│ │ 2025-02  │ 10500  │ 525      │ 500      │ 待收付  │ 11525  │递增│ │
│ │ ...      │ ...    │ ...      │ ...      │ ...     │ ...    │    │ │
│ └──────────┴────────┴──────────┴──────────┴─────────┴────────┴────┘ │
│ ──────────────────────────────────────────────────────────────────  │
│ 合计: 租金 345,000 | 物业费 17,500 | 推广费 18,000 | 总计 380,500 │
│ （已扣除免租金额: 租金 26,525 + 物业费 1,000 = 27,525 元）          │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.5 应收应付计划Tab（新增）

```
┌─────────────────────────────────────────────────────────────────────┐
│ 【收付计划】  [生成计划] [导出Excel]                                │
├─────────────────────────────────────────────────────────────────────┤
│ ┌──────────┬────────────┬────────────┬──────────┬─────────┬────────┐ │
│ │ 计划日期 │ 费用周期   │ 截止日期   │ 金额     │ 状态    │ 操作   │ │
│ ├──────────┼────────────┼────────────┼──────────┼─────────┼────────┤ │
│ │ 2024-01-│ 01月       │ 2024-01-10 │ 500      │ ✓ 已付  │ [详情] │ │
│ │ 2024-02-│ 02月       │ 2024-02-10 │ 11000    │ ✓ 已付  │ [详情] │ │
│ │ 2024-03-│ 03月       │ 2024-03-10 │ 11000    │ ⚠ 逾期  │ [收款] │ │
│ │ 2024-04-│ 04月       │ 2024-04-10 │ 11000    │ 待收付  │ [收款] │ │
│ │ ...      │ ...        │ ...        │ ...      │ ...     │ ...    │ │
│ └──────────┴────────────┴────────────┴──────────┴─────────┴────────┘ │
│                                                                     │
│ 逾期提醒: 1笔逾期，逾期金额 11000元，滞纳金 165元（逾期3天）        │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 九、业务规则确认（已确认）

### 9.1 业务规则

| 问题 | 答案 | 说明 |
|------|------|------|
| 免租期内是否所有费用项都可配置豁免？ | **是，由用户选择** | 免租期一般豁免租金，但物业费等其他费用也可能涉及，由用户自行选择 |
| 滞纳金是否有上限？ | **可选设置** | 滞纳金可设置比例，上限为可选项（非必须） |
| 付款计划是否支持提前收款优惠？ | **暂不实现** | 后续迭代 |
| 费用递增是按自然年度还是合同年度？ | **灵活设置** | 合同期内可分解多个时间段（不限于自然年或合同年），每段可独立设置递增规则 |

### 9.2 技术方案

| 问题 | 方案 |
|------|------|
| 多选数据存储 | **使用关联表**（更规范，便于查询统计） |
| 月度分解数据 | **保存时生成 + 手动刷新**（非实时计算） |
| 历史合同数据 | **暂不迁移**（新合同使用新逻辑） |

---

## 十、租金条款页面设置顺序（重要 - 已更新）

### 10.1 用户操作流程设计（简化版）

**核心原则**：分段配置一体化，每个分段包含时间、费用、免租、付款全部设置。

```
┌─────────────────────────────────────────────────────────────────────┐
│                        租金条款设置流程（简化版）                    │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  Step 1: 添加分段（一次性完成所有配置）                             │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  [+ 添加分段]                                               │   │
│  │                                                             │   │
│  │  分段列表:                                                  │   │
│  │  ┌───────────────────────────────────────────────────────┐ │   │
│  │  │ 分段1: 2024-01-01 ~ 2024-12-31            [展开/编辑] │ │   │
│  │  │   租金: 固定100元/㎡/月 | 付款: 月付 | 免租: 1月      │ │   │
│  │  ├───────────────────────────────────────────────────────┤ │   │
│  │  │ 分段2: 2025-01-01 ~ 2025-12-31（递增5%）  [展开/编辑] │ │   │
│  │  │   租金: 固定105元/㎡/月 | 付款: 季付 | 免租: 无      │ │   │
│  │  ├───────────────────────────────────────────────────────┤ │   │
│  │  │ 分段3: 2026-01-01 ~ 2026-12-31（递增5%）  [展开/编辑] │ │   │
│  │  │   租金: 阶梯扣点 | 付款: 月付 | 免租: 无             │ │   │
│  │  └───────────────────────────────────────────────────────┘ │   │
│  └─────────────────────────────────────────────────────────────┘   │
│                              ↓                                      │
│  Step 2: 生成月度分解 & 收付计划                                   │
│  ┌─────────────────────────────────────────────────────────────┐   │
│  │  [生成月度分解表]  [生成收付计划]  [导出Excel]             │   │
│  └─────────────────────────────────────────────────────────────┘   │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

### 10.2 分段详情配置界面（一体化）

```
┌─────────────────────────────────────────────────────────────────────┐
│ 分段配置                                                      [×]  │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│ 【时间段设置】                                                      │
│ ┌─────────────────────────────────────────────────────────────┐    │
│ │ 分段名称: [第1年度          ]                               │    │
│ │ 开始日期: [2024-01-01 📅]   结束日期: [2024-12-31 📅]       │    │
│ │ 递增设置: ○ 无递增  ○ 在上一段基础上递增  ○ 自定义值       │    │
│ │           递增比例: [    ] %                                │    │
│ └─────────────────────────────────────────────────────────────┘    │
│                                                                     │
│ 【租金设置】                                                        │
│ ┌─────────────────────────────────────────────────────────────┐    │
│ │ 计租方式: [固定租金 ▼]                                      │    │
│ │                                                             │    │
│ │ ┌─ 固定租金 ─────────────────────────────────────────────┐ │    │
│ │ │ 租金标准: [100]  单位: [元/㎡/月 ▼]                    │ │    │
│ │ └────────────────────────────────────────────────────────┘ │    │
│ │                                                             │    │
│ │ ┌─ 扣点租金 ─────────────────────────────────────────────┐ │    │
│ │ │ 扣率设置: [+ 添加扣率段]                                │ │    │
│ │ │ ┌──────────┬──────────┬────────┐                        │ │    │
│ │ │ │ 销售额起 │ 销售额止 │ 扣率% │                        │ │    │
│ │ │ ├──────────┼──────────┼────────┤                        │ │    │
│ │ │ │ 0        │ 10,000   │ 5%    │                        │ │    │
│ │ │ │ 10,001   │ 100,000  │ 6%    │                        │ │    │
│ │ │ │ 100,001  │ 以上     │ 7%    │                        │ │    │
│ │ │ └──────────┴──────────┴────────┘                        │ │    │
│ │ │ 计算方式: ○ 阶梯分段  ○ 打通全部                       │ │    │
│ │ │                                                         │ │    │
│ │ │ 【阶梯分段说明】每段销售额按对应扣率单独计算           │ │    │
│ │ │   例: 销售50000元 = 10000×5% + 40000×6% = 2900元      │ │    │
│ │ │                                                         │ │    │
│ │ │ 【打通全部说明】按总销售额对应最高档扣率统一计算       │ │    │
│ │ │   例: 销售50000元 = 50000×6% = 3000元                  │ │    │
│ │ └────────────────────────────────────────────────────────┘ │    │
│ │                                                             │    │
│ │ ┌─ 固定+扣点 ────────────────────────────────────────────┐ │    │
│ │ │ 固定租金: [10000] 元/月  +  扣点: [以上扣率配置]       │ │    │
│ │ └────────────────────────────────────────────────────────┘ │    │
│ │                                                             │    │
│ │ ┌─ 保底+扣点取高 ────────────────────────────────────────┐ │    │
│ │ │ 保底金额: [8000] 元/月  +  扣点: [以上扣率配置]        │ │    │
│ │ │ 实际租金 = MAX(保底金额, 按扣率计算的金额)              │ │    │
│ │ └────────────────────────────────────────────────────────┘ │    │
│ └─────────────────────────────────────────────────────────────┘    │
│                                                                     │
│ 【其他费用】                                           [+ 添加费用] │
│ ┌─────────────────────────────────────────────────────────────┐    │
│ │ ┌─────────┬──────────┬────────┬─────────┬─────────┐         │    │
│ │ │ 费用名  │ 计费方式 │ 金额   │ 递增    │ 操作    │         │    │
│ │ ├─────────┼──────────┼────────┼─────────┼─────────┤         │    │
│ │ │ 物业费  │ 元/㎡/月 │ 5      │ ✓ 跟随  │ [删除]  │         │    │
│ │ │ 推广费  │ 元/月    │ 500    │ -       │ [删除]  │         │    │
│ │ │ 保证金  │ 一次性   │ 30000  │ -       │ [删除]  │         │    │
│ │ └─────────┴──────────┴────────┴─────────┴─────────┘         │    │
│ └─────────────────────────────────────────────────────────────┘    │
│                                                                     │
│ 【免租期设置】（本分段内的免租）                      [+ 添加免租] │
│ ┌─────────────────────────────────────────────────────────────┐    │
│ │ ┌───┬─────────────┬─────────────┬────────────────┬───────┐  │    │
│ │ │ # │ 开始日期    │ 结束日期    │ 豁免费用项     │ 金额   │  │    │
│ │ ├───┼─────────────┼─────────────┼────────────────┼───────┤  │    │
│ │ │ 1 │ 2024-01-01  │ 2024-01-31  │ ☑租金 ☑物业费 │10,500 │  │    │
│ │ └───┴─────────────┴─────────────┴────────────────┴───────┘  │    │
│ │ 本段免租金额合计: 10,500 元                                 │    │
│ └─────────────────────────────────────────────────────────────┘    │
│                                                                     │
│ 【付款方式设置】（本分段的付款规则）                               │
│ ┌─────────────────────────────────────────────────────────────┐    │
│ │ 付款方式: [月付 ▼]     截止日: [当月 10] 号                  │    │
│ │ 滞纳金: [☑ 启用]       规则: [0.05] %/天  上限: [1000] 元    │    │
│ │ 宽限期: [3] 天                                               │    │
│ └─────────────────────────────────────────────────────────────┘    │
│                                                                     │
├─────────────────────────────────────────────────────────────────────┤
│                              [取消]        [确定]                   │
└─────────────────────────────────────────────────────────────────────┘
```

### 10.3 阶梯扣率详解

**扣率配置表结构**：
```
┌──────────┬──────────┬────────┐
│ 销售额起 │ 销售额止 │ 扣率% │
├──────────┼──────────┼────────┤
│ 0        │ 10,000   │ 5.0%  │  ← 第1档：0-1万
│ 10,001   │ 50,000   │ 6.0%  │  ← 第2档：1万-5万
│ 50,001   │ 100,000  │ 7.0%  │  ← 第3档：5万-10万
│ 100,001  │ ∞        │ 8.0%  │  ← 第4档：10万以上
└──────────┴──────────┴────────┘
```

**计算方式对比**：

| 方式 | 说明 | 示例（销售额80,000元） |
|------|------|------------------------|
| **阶梯分段** | 每段销售额按对应扣率分别计算后求和 | 10000×5% + 40000×6% + 30000×7% = 500+2400+2100 = **5000元** |
| **打通全部** | 按总销售额对应的最高档扣率统一计算 | 80000×7% = **5600元** |

**数据库设计**：
```sql
-- 合同分段扣率配置表（新增）
CREATE TABLE contract_period_commission (
    id BIGINT NOT NULL COMMENT 'ID',
    period_id BIGINT NOT NULL COMMENT '合同分段ID',
    tier_index INT NOT NULL COMMENT '扣率档位序号',
    sales_start DECIMAL(12,2) NOT NULL COMMENT '销售额起始值',
    sales_end DECIMAL(12,2) COMMENT '销售额结束值（NULL表示无限）',
    commission_rate DECIMAL(5,2) NOT NULL COMMENT '扣率%',
    sort_order INT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_period_id (period_id),
    UNIQUE KEY uk_period_tier (period_id, tier_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同分段扣率配置表';
```

**字段改造（contract_period表新增字段）**：
```sql
ALTER TABLE contract_period
    ADD COLUMN commission_calc_type VARCHAR(20) COMMENT '扣率计算方式(TIERED/FLAT)',
    ADD COLUMN payment_method_id BIGINT COMMENT '付款方式ID',
    ADD COLUMN custom_due_day INT COMMENT '自定义付款截止日',
    ADD COLUMN late_fee_enabled TINYINT DEFAULT 1 COMMENT '是否启用滞纳金',
    ADD COLUMN late_fee_type VARCHAR(20) COMMENT '滞纳金类型',
    ADD COLUMN late_fee_value DECIMAL(10,4) COMMENT '滞纳金值',
    ADD COLUMN late_fee_cap DECIMAL(12,2) COMMENT '滞纳金上限',
    ADD COLUMN grace_days INT DEFAULT 0 COMMENT '宽限期';
```

### 10.4 分段与费用的关系（更新版）

```
合同期限（3年）
    │
    ├── 分段1: 2024-01-01 ~ 2024-12-31
    │       │
    │       ├── 时间设置: 无递增
    │       ├── 租金: 固定 100元/㎡/月
    │       ├── 物业费: 5元/㎡/月
    │       ├── 推广费: 500元/月
    │       ├── 保证金: 30000元
    │       ├── 免租: 2024-01 全月（租金+物业费）
    │       └── 付款: 月付，10号前，滞纳金0.05%/天
    │
    ├── 分段2: 2025-01-01 ~ 2025-12-31
    │       │
    │       ├── 时间设置: 在分段1基础上递增5%
    │       ├── 租金: 固定 105元/㎡/月（自动递增）
    │       ├── 物业费: 5.25元/㎡/月（自动递增）
    │       ├── 推广费: 500元/月（不递增）
    │       ├── 免租: 无
    │       └── 付款: 季付，首月15号前，滞纳金0.05%/天
    │
    └── 分段3: 2026-01-01 ~ 2026-12-31
            │
            ├── 时间设置: 自定义值
            ├── 租金: 阶梯扣点（5%-8%）
            │         ┌──────────┬──────────┬────────┐
            │         │ 0-10万   │ 10-50万  │ 50万+  │
            │         │ 5%       │ 6%       │ 8%     │
            │         └──────────┴──────────┴────────┘
            ├── 物业费: 5.5元/㎡/月
            ├── 免租: 无
            └── 付款: 月付，10号前，滞纳金0.03%/天
```

### 10.5 递增设置规则

| 递增类型 | 说明 | 示例 |
|----------|------|------|
| 无递增 | 该段费用与上一段相同 | 稳定期 |
| 按比例递增 | 在上一段基础上增加X% | 每年递增5% |
| 按固定金额递增 | 在上一段基础上增加固定金额 | 每月增加100元 |
| 自定义值 | 直接输入该段的实际值 | 特殊约定 |

**递增应用范围**：
- ✅ 租金（支持递增）
- ✅ 物业费（支持递增）
- ❌ 推广费（一般不递增）
- ❌ 保证金（一次性费用）

---

## 十一、最终实施计划（确认版 - 已更新）

### Phase 1: 基础信息改造（P0）⭐⭐⭐⭐⭐
1. 签约部门 - 改为组织下拉选择
2. 招商人员 - 改为用户下拉选择

### Phase 2: 签约公司基础功能（P1）⭐⭐⭐⭐
1. 使用已有 `base_contract_subject` 表
2. 合同表关联签约主体
3. 前端多选组件

### Phase 3: 多选功能改造（P1）⭐⭐⭐⭐
1. 铺位多选 + 面积合计
2. 品牌多选 + 主品牌指定

### Phase 4: 费用项目基础配置（P2）⭐⭐⭐
1. 创建 `base_fee_item` 费用项目基础表
2. 后端 CRUD + 前端管理页面
3. 预置系统常用费用项

### Phase 5: 付款方式配置（P2）⭐⭐⭐
1. 创建 `base_payment_method` 付款方式基础表
2. 后端 CRUD + 前端管理页面
3. 预置系统默认付款方式

### Phase 6: 合同分段配置（P2）⭐⭐⭐⭐⭐ 【核心改造】
**一体化分段配置，包含：**
1. 创建 `contract_period` 表（含付款、免租相关字段）
2. 创建 `contract_period_commission` 阶梯扣率表
3. 创建 `contract_fee_item` 费用项关联表
4. 创建 `contract_free_period` 免租段表
5. **前端分段配置组件（一体化界面）**：
   - 时间段设置 + 递增规则
   - 租金设置（含阶梯扣率配置）
   - 其他费用设置
   - 免租期设置（合并到此步骤）
   - 付款方式设置（合并到此步骤）
6. 后端分段数据保存/查询

### Phase 7: 费用月度分解（P3）⭐⭐⭐⭐
1. 创建 `contract_monthly_fee` 表
2. 根据分段配置生成月度分解
3. 处理免租期、递增、阶梯扣率
4. 前端月度费用表展示
5. 导出Excel功能

### Phase 8: 应收应付计划（P3）⭐⭐⭐
1. 创建 `contract_payment_plan` 表
2. 根据每个分段的付款方式自动生成收付计划
3. 滞纳金自动计算
4. 前端收付计划展示

---

## 十二、新增数据库表汇总（更新版）

| 序号 | 表名 | 说明 | Phase |
|------|------|------|-------|
| 1 | `contract_asset` | 合同-铺位关联 | P3 |
| 2 | `contract_brand` | 合同-品牌关联 | P3 |
| 3 | `contract_company_rel` | 合同-签约公司关联 | P2 |
| 4 | `base_fee_item` | 费用项目基础表 | P4 |
| 5 | `base_payment_method` | 付款方式基础表 | P5 |
| 6 | `contract_period` | 合同分段表（含付款、免租字段） | P6 |
| 7 | `contract_period_commission` | 分段阶梯扣率表 | P6 |
| 8 | `contract_fee_item` | 分段费用项关联表 | P6 |
| 9 | `contract_free_period` | 分段免租段表 | P6 |
| 10 | `contract_monthly_fee` | 合同月度费用分解表 | P7 |
| 11 | `contract_payment_plan` | 应收应付计划表 | P8 |

**删除的表**（已合并）：
- ~~`contract_payment_config`~~ → 合并到 `contract_period`

---

## 十三、需求补充（2026-02-14）

### 13.1 分段自动拆分功能

**需求说明**：
- 分段配置既要允许**手动添加**，也要支持**自动拆分**
- 自动拆分方式：
  - **按自然年月**：按日历年分段
  - **按合同年月**：按合同周年分段

**示例（合同期 2026.04.15 - 2029.04.14）**：

| 拆分方式 | 分段结果 |
|----------|----------|
| 按自然年月 | 4段：2026.04.15-2026.12.31、2027.01.01-2027.12.31、2028.01.01-2028.12.31、2029.01.01-2029.04.14 |
| 按合同年月 | 3段：2026.04.15-2027.04.14、2027.04.15-2028.04.14、2028.04.15-2029.04.14 |

**月度分解原则**：
- 自然月：首月和末月可能为非整月，按实际天数折算
- 合同月：每月都是完整月（如合同月从4月15日开始，则每月都是15日-14日）

**操作方式**：自动拆分 + 手动修改组合

---

### 13.2 递增设置简化

**调整内容**：
- 原方案：三个选项（无递增 / 在上一段基础上递增 / 自定义值）
- **新方案**：两个选项
  - ○ 无递增
  - ○ 递增设置 → 显示递增比例输入框

**位置调整**：递增设置移入"租金设置"区块内，更符合操作逻辑

---

### 13.3 租金计算方式扩展

**新增计算方式**：

| 计算方式 | 说明 | 计算公式 |
|----------|------|----------|
| 月租金 | 每月固定/每平米 | 单价 × 面积（现有） |
| 日租金 | 每天每平米 | 单价 × 面积 × 当月天数 |
| 年租金 | 年度总额按天折算 | (年租金总额 ÷ 365) × 实际天数 |

**年租金说明**：
- 年租金适用于整年签约场景
- 不足整月时按实际天数折算
- 公式：月租金 = 年租金总额 / 365 × 当月实际计租天数

---

### 13.4 其他费用完善

**计费方式补充**：

| 计费方式 | 说明 | 示例 |
|----------|------|------|
| 每月每平米 | 单价 × 面积 | 5元/㎡/月 |
| 月固定 | 每月固定金额 | 500元/月 |
| 年固定 | 年度固定金额 | 6000元/年 |
| 一次性 | 仅收取一次 | 30000元 |
| 按比例 | 按租金比例 | 租金的10% |

**默认费用规则**：
- 在费用项目基础表（base_fee_item）中增加 `auto_create` 字段
- 标记为"自动创建"的费用项，在新建合同分段时自动添加到费用列表
- 用户可手动删除或修改

---

### 13.5 付款方式灵活设置（重要）

**核心概念**：引入"出单日"概念

**设置项**：
| 设置项 | 说明 | 示例 |
|--------|------|------|
| 付款周期 | 月付/季付/半年付/年付 | 季付 |
| 出单时机 | 提前/当期 | 提前1个月 |
| 出单日期 | 周期内第几个月的第几天 | 首月15号 |
| 付款截止日 | 出单后的付款期限 | 出单日后10天 |

**示例说明**：

```
场景：季付，费用周期为2、3、4月

方案A（提前出单）：
- 出单时机：提前1个月
- 出单日期：首月（2月）的15号 → 实际出单日：1月15日
- 付款截止：出单后10天 → 截止日：1月25日

方案B（当期出单）：
- 出单时机：当期
- 出单日期：首月（2月）的15号 → 实际出单日：2月15日
- 付款截止：出单后10天 → 截止日：2月25日
```

**数据库字段改造**（contract_period 表）：
```sql
-- 付款配置字段
payment_cycle VARCHAR(20) COMMENT '付款周期(MONTHLY/QUARTERLY/SEMI_ANNUAL/YEARLY)',
bill_generate_type VARCHAR(20) COMMENT '出单时机(PREPAID/CURRENT)', -- 提前/当期
bill_generate_month INT COMMENT '出单月份(周期内第几个月,1=首月)',
bill_generate_day INT COMMENT '出单日期(几号)',
payment_due_days INT COMMENT '付款期限(出单后几天)',
```

---

### 13.6 月度分解增加列

**新增列**：

| 列名 | 说明 |
|------|------|
| 期数 | 该月属于第几个付款周期，如"第3期" |
| 出单日 | 该期账单的出单日期 |

**示例**：

| 月份 | 期数 | 出单日 | 租金 | 物业费 | 合计 |
|------|------|--------|------|--------|------|
| 2024-01 | 第1期 | 2024-01-10 | 18000 | 900 | 18900 |
| 2024-02 | 第1期 | 2024-01-10 | 18000 | 900 | 18900 |
| 2024-03 | 第1期 | 2024-01-10 | 18000 | 900 | 18900 |
| 2024-04 | 第2期 | 2024-04-10 | 18000 | 900 | 18900 |

---

### 13.7 新增收款方式字段

**位置**：基础信息Tab，合同期限区块后

**字段设置**：

| 字段名 | 类型 | 选项 | 必填 |
|--------|------|------|------|
| 收款类型 | 下拉选择 | 统收 / 自收 | ✓ |

**选项说明**：

| 类型 | 说明 |
|------|------|
| **统收** | 商场统一收取款项，按合同约定周期与商户结算 |
| **自收** | 商户自行收取款项，按约定周期向商场上缴费用 |

**数据库字段**：
```sql
ALTER TABLE merchant_contract
    ADD COLUMN payment_collection_type VARCHAR(20) DEFAULT 'UNIFIED' COMMENT '收款方式(UNIFIED=统收/SELF=自收)';
```

---

## 十三.8 保留现有合同约定内容

**说明**：在租金条款Tab底部保留现有合同约定相关内容，不做改动。

| 内容 | 说明 |
|------|------|
| 特殊条款 | 文本域，记录合同特殊约定条款 |
| 合同附件 | 文件上传组件，支持多文件上传（最多10个，单个≤20MB） |
| 备注 | 文本域，记录其他需要备注的信息 |

**附件支持格式**：PDF、Word、图片（jpg/png等）

---

## 十四、状态：需求补充完成

> **文档状态**：需求已补充，待用户确认
> **更新时间**：2026-02-14
> **补充内容**：分段自动拆分、递增简化、租金计算扩展、付款方式灵活设置、月度分解增加列

**下一步行动**：更新原型设计，用户确认后开始实施
