# CONSENSUS - 商品管理重构（v3）

## 背景

当前商品管理已实现基础 CRUD、合同绑定、批量导入等功能。但存在以下问题需要重构：
1. 商品类型语义错误（经营类型 vs 商品类型）
2. 缺少 SKU 拆码管理（一个商品可拆分多个 SKU）
3. 商品自然属性字段不足（参考行业标准截屏，缺失约 20+ 字段）
4. 条码/SKU 编码无自动生成规则
5. **规模化设计不足**（百万级商品 × 多渠道经营 × 批量调价场景）

## 规模化设计（决策7）

### 数据量预估

| 场景 | 数据量 |
|------|--------|
| 商品总数 | 1,000,000 |
| 平均每商品 SKU 数 | 1~5（取均值 3） |
| SKU 总量 | ~3,000,000 |
| 经营渠道（门店/组织） | 30 |
| 平均每商品覆盖渠道 | 10（不是全渠道铺货） |
| **渠道定价记录** | **~10,000,000 ~ 30,000,000** |
| 每年批量调价次数 | ~50~100 次 |
| 每次调价影响商品 | ~100,000 ~ 1,000,000 |

### 当前结构的问题

```
merchant_product_contract（绑定表，混合了3种关注点）
  ├── 关系绑定：product_id ↔ contract_id ↔ merchant_id
  ├── 结算条款：commission_rate, settlement_method
  └── 定价数据：retail_price, cost_price          ← 高频变更
  
问题：
1. 批量调价 → 需 UPDATE 含 4-5 个 JOIN 的复杂记录 → 慢
2. POS 查价 → 要 JOIN 合同、商户、铺位表 → 慢
3. 无价格历史 → 调价无审计追踪
4. 价格与绑定耦合 → 改价影响绑定关系索引
```

### 解决方案：关系层与定价层分离

**核心思路**：将「合同绑定关系」和「渠道定价」拆为独立表，各管各的事。

```
merchant_product_contract（合同绑定 - 关系层）
  → 稳定，不常变（签合同时建，退场时删）
  → 管什么商品在什么合同下经营
  → 管结算条款（扣率、结算方式）

product_channel_price（渠道定价 - 价格层）[NEW]
  → 高频读写（批量调价、POS 查价）
  → 独立表，无 JOIN 负担
  → 一个商品 × 一个渠道 = 一条价格记录
  → 支持批量操作、历史追踪

product_price_history（价格变更记录）[NEW]
  → 每次调价自动记录
  → 支持回溯、审计
```

### 新表结构设计

#### product_channel_price（渠道定价表）

```sql
CREATE TABLE `product_channel_price` (
  `id`                bigint NOT NULL COMMENT '主键',
  `product_id`        bigint NOT NULL COMMENT '商品ID',
  `sku_id`            bigint DEFAULT NULL COMMENT 'SKU ID（NULL表示商品级定价）',
  `org_id`            bigint NOT NULL COMMENT '组织/渠道ID（门店、线上渠道等）',
  `contract_id`       bigint DEFAULT NULL COMMENT '来源合同ID（价格由哪个合同约定）',
  `retail_price`      decimal(12,2) DEFAULT NULL COMMENT '零售价/吊牌价',
  `cost_price`        decimal(12,2) DEFAULT NULL COMMENT '成本价/采购价',
  `effective_date`    date DEFAULT NULL COMMENT '生效日期',
  `status`            tinyint(1) DEFAULT 1 COMMENT '1=生效 0=停用',
  `create_by`         varchar(50) DEFAULT NULL,
  `create_time`       datetime DEFAULT NULL,
  `update_by`         varchar(50) DEFAULT NULL,
  `update_time`       datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_org` (`product_id`, `org_id`),
  KEY `idx_org_product` (`org_id`, `product_id`),
  KEY `idx_contract` (`contract_id`),
  KEY `idx_sku_org` (`sku_id`, `org_id`)
) COMMENT='商品渠道定价表';
```

**设计要点**：
- `UNIQUE KEY (product_id, org_id)` — 一个商品在一个渠道只有一条定价
- 合同绑定签立时自动创建定价记录
- 批量调价只操作此表，不影响绑定关系

#### product_price_history（价格变更记录表）

```sql
CREATE TABLE `product_price_history` (
  `id`                bigint NOT NULL COMMENT '主键',
  `product_id`        bigint NOT NULL COMMENT '商品ID',
  `org_id`            bigint NOT NULL COMMENT '组织/渠道ID',
  `change_type`       varchar(20) NOT NULL COMMENT '变更类型：SINGLE/BATCH/IMPORT',
  `batch_no`          varchar(50) DEFAULT NULL COMMENT '批次号（批量调价关联）',
  `old_retail_price`  decimal(12,2) DEFAULT NULL COMMENT '原零售价',
  `new_retail_price`  decimal(12,2) DEFAULT NULL COMMENT '新零售价',
  `old_cost_price`    decimal(12,2) DEFAULT NULL COMMENT '原成本价',
  `new_cost_price`    decimal(12,2) DEFAULT NULL COMMENT '新成本价',
  `change_reason`     varchar(500) DEFAULT NULL COMMENT '调价原因',
  `changed_by`        varchar(50) DEFAULT NULL COMMENT '操作人',
  `changed_at`        datetime NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_org` (`product_id`, `org_id`),
  KEY `idx_batch` (`batch_no`),
  KEY `idx_changed_at` (`changed_at`)
) COMMENT='价格变更记录表';
```

### 关系绑定表精简

```
merchant_product_contract（精简后 - 去掉价格字段）
  ├── product_id        → 商品
  ├── contract_id       → 合同
  ├── merchant_id       → 商户
  ├── org_id            → 组织/渠道
  ├── commission_rate   → 扣率（结算条款，非价格）
  ├── settlement_method → 结算方式
  ├── is_default        → 是否默认商品
  ├── status            → 状态
  └── (retail_price, cost_price → 迁移到 product_channel_price)
```

### 优化后的实体关系

```
┌───────────────────────┐     ┌─────────────────────┐
│  merchant_product     │     │    product_sku      │
│  (商品主数据)          │ 1─N │   (SKU拆码)         │
│  100万级              │     │   300万级           │
└───────┬───────────────┘     └──────┬──────────────┘
        │                            │
        │ product_id                 │ sku_id (可选)
        │                            │
        ▼                            ▼
┌────────────────────────────────────────────────────┐
│  product_channel_price（渠道定价表）                 │
│  1000万~3000万级                                    │
│                                                    │
│  ★ 独立表，无 JOIN 负担                             │
│  ★ 批量调价只操作此表                               │
│  ★ POS 查价：WHERE org_id=? AND product_id=?       │
│                                                    │
│  product_id + org_id → UNIQUE（一个商品一个渠道一条） │
│  contract_id → 来源合同                             │
│  retail_price, cost_price → 定价数据                │
└───────────────────────┬────────────────────────────┘
                        │ 调价时自动记录
                        ▼
┌────────────────────────────────────────────────────┐
│  product_price_history（价格变更记录）               │
│  按批次号 batch_no 关联一次批量调价操作               │
└────────────────────────────────────────────────────┘

同时：
┌────────────────────────────────────────────────────┐
│  merchant_product_contract（合同绑定 - 精简）        │
│  只管关系和结算条款，不管价格                          │
│  签合同时 → 同时在 product_channel_price 建定价记录   │
│  退场时   → 同时删/停定价记录                         │
└────────────────────────────────────────────────────┘
```

### 批量调价流程设计

```
场景：商户 A 在北京店的所有商品零售价上调 5%

1. 创建调价批次
   → INSERT batch_no = 'ADJ-20260402-001', reason = '年度调价'

2. 执行批量调价（一条 SQL）
   UPDATE product_channel_price
   SET retail_price = retail_price * 1.05,
       update_by = 'admin',
       update_time = NOW()
   WHERE org_id = 100  -- 北京店
     AND contract_id IN (SELECT id FROM merchant_contract WHERE merchant_id = ?)
     AND status = 1

3. 记录变更历史（批量 INSERT）
   INSERT INTO product_price_history (...)
   SELECT product_id, org_id, 'BATCH', 'ADJ-20260402-001',
          old_price, new_price, ...
   FROM product_channel_price
   WHERE org_id = 100 AND ...

4. 完成（前端展示调价结果摘要）
```

### POS 查价性能优化

```
方式1：直接查表（索引命中）
  SELECT retail_price FROM product_channel_price
  WHERE org_id = ? AND product_id = ?
  -- 命中 UNIQUE KEY uk_product_org，微秒级

方式2：扫码查价（需 JOIN SKU）
  SELECT pcp.retail_price FROM product_channel_price pcp
  JOIN product_sku ps ON ps.product_id = pcp.product_id
  WHERE pcp.org_id = ? AND ps.barcode = ?
  -- 命中 idx_barcode + uk_product_org

方式3：Redis 缓存（高频场景）
  key: price:{org_id}:{product_id} → retail_price
  调价时同步更新缓存
```

### 索引策略

| 表 | 索引 | 用途 |
|----|------|------|
| product_channel_price | `uk_product_org (product_id, org_id)` | 唯一约束 + POS 查价 |
| product_channel_price | `idx_org_product (org_id, product_id)` | 按渠道查商品价格 |
| product_channel_price | `idx_contract (contract_id)` | 按合同查定价列表 |
| product_sku | `idx_barcode (barcode)` | 扫码查 SKU |
| product_sku | `idx_product_id (product_id)` | 按商品查 SKU 列表 |
| product_price_history | `idx_batch (batch_no)` | 按批次查调价记录 |
| product_price_history | `idx_changed_at (changed_at)` | 按时间查变更 |

### 数据迁移策略

现有 `merchant_product_contract` 表中的 `retail_price`、`cost_price` 迁移到 `product_channel_price`：

```sql
-- 1. 创建 product_channel_price 表
-- 2. 从绑定表迁移数据
INSERT INTO product_channel_price (id, product_id, org_id, contract_id, retail_price, cost_price, status, create_by, create_time)
SELECT id, product_id, org_id, contract_id, retail_price, cost_price, status, create_by, create_time
FROM merchant_product_contract
WHERE deleted = 0;

-- 3. 绑定表去掉价格字段（ALTER TABLE 列）
-- 4. 验证数据一致性
```

## 关键决策记录

### 决策1：商品类型修正

| 项目 | 当前 | 重构后 |
|------|------|--------|
| `product_type` 字段 | LEASE/JOINT/SELF（经营类型） | **SINGLE**（单品）/ **CATEGORY**（品类） |
| 经营类型归属 | 错误地放在商品表 | 由合同绑定决定，不在商品自然属性中 |

- **单品**：一品一价，有固定零售价
- **品类**：无固定价格，POS 交易时手动输入实际售价

### 决策2：SKU 拆码体系

**核心逻辑**：商品编码 ≠ SKU 编码，是一对多关系

```
商品编码（1个）
  ├── 默认：1个 SKU（商品编码 = SKU编码，不拆码）
  └── 按需拆码：N 个 SKU（如口红按色号拆 5 个 SKU）
```

**规则**：
- 每个商品至少有 1 个默认 SKU（创建时自动生成）
- 拆码可选，取决于管理精细化需求
- 每个 SKU 独立拥有：条码、属性值
- 拆码属性由商品预先定义维度名称（如"色号"、"花色"、"尺码"）

**拆码示例**：
```
口红商品（attr1_name="色号"）：
  值列表 = ["#01", "#02", "#03", "#04", "#05"]
  → 自动生成 5 个 SKU

服装商品（attr1_name="花色", attr2_name="尺码"）：
  花色值 = ["红", "蓝", "绿", "黄", "紫"]  （5个）
  尺码值 = ["S", "M"]                      （2个）
  → 自动生成 5×2 = 10 个 SKU（笛卡尔积）
```

### 决策3：销售上报定位到 SKU 级

| 项目 | 说明 |
|------|------|
| 上报粒度 | 精确到 SKU（`sku_id`） |
| 默认 1:1 场景 | 商品 = 1 个 SKU，上报时自动用该 SKU |
| 多 SKU 场景 | 其中 1 个 SKU 打上 **销售上报标记**（`is_sales_default`），销售上报时自动选用 |
| 兼容 | 保留 `product_id` 字段，新增 `sku_id` 字段 |

### 决策4：价格归属 —— 多渠道定价模型

**核心理念**：商品自身无价格。价格由「商品 + 合同 + 组织渠道」三者共同决定。

```
                        ┌── 北京店合同（org_id=100）── 零售价 199, 成本价 120
                        │
A商品（口红） ──────────┼── 上海店合同（org_id=200）── 零售价 219, 成本价 130
                        │
                        └── 线上渠道合同（org_id=300）── 零售价 189, 成本价 110
```

**价格三层关系**：

| 层级 | 说明 | 示例 |
|------|------|------|
| **商品层** | 无价格字段，只有自然属性 | 名称、规格、产地... |
| **SKU 层** | 无价格字段，只有拆码属性和条码 | 色号、尺码、条码... |
| **合同绑定层** | 价格在此，由合同+组织渠道决定 | 零售价、成本价、扣率... |

**多渠道定价规则**：
- 同一商品可绑定不同组织的合同（跨渠道经营）
- 每个合同绑定独立定价，互不影响
- 零售价跨渠道一般相同，但**允许不同**（取决于合同约定）
- 成本价/采购价通常不同（不同渠道进货条件不同）

**数据模型体现**：

```
merchant_product_contract（合同绑定表，不变）
  ├── product_id      → 商品
  ├── contract_id     → 合同（关联合同约定的组织/渠道）
  ├── merchant_id     → 商户
  ├── org_id          → 组织/渠道（合同所属组织）
  ├── commission_rate → 扣率
  ├── retail_price    → 零售价（本渠道）
  ├── cost_price      → 成本价（本渠道）
  └── settlement_method → 结算方式
```

**查询逻辑**：某渠道下某商品的价格 = `按 org_id + product_id 查合同绑定记录`

### 决策5：编码规则 —— 纯数字 + 组合段式编码

#### 5.1 核心需求

| 需求 | 原因 |
|------|------|
| **纯数字编码** | POS 机仅有数字键盘，无法输入字母 |
| **组合段式** | 编码由「品类 + 商户 + 流水号」等业务段拼接而成 |
| **可配置** | 段的组成、位数、顺序可在编码规则页面配置 |

#### 5.2 新增 COMPOSITE 编码模式

现有三种模式（PURE_SEQ / DATE_SEQ / HIERARCHICAL）无法满足组合段式需求。
需在 `sys_code_rule` 的 `code_pattern` 枚举中新增 **COMPOSITE**（组合段式）模式。

**编码结构**：多个业务段 + 1个序列段，纯数字拼接。

```
示例配置：品类(2位) + 商户(4位) + 流水(4位)

品类化妆品=01，商户=0001 → 编码: 0100010001
品类化妆品=01，商户=0001 → 编码: 0100010002  （流水+1）
品类化妆品=01，商户=0002 → 编码: 0100020001  （换商户，流水重置）
品类服装=02，商户=0001   → 编码: 0200010001  （换品类，流水重置）
```

**序列隔离机制**：流水号按「非序列段」的组合值隔离，同一组合共享一个序列计数器。
已有 `sys_code_sequence.sequence_key` 字段天然支持——将非序列段拼接为 sequence_key 即可。

#### 5.3 COMPOSITE 模式数据模型

**`sys_code_rule` 表新增字段**：

| 字段 | 列名 | 类型 | 说明 |
|------|------|------|------|
| 段配置 | `segments_config` | text / JSON | 组合段的定义（JSON数组） |

**`segments_config` JSON 结构**：

```json
[
  {"source": "CATEGORY",  "length": 2, "name": "品类",   "required": true},
  {"source": "MERCHANT",  "length": 4, "name": "商户",   "required": true},
  {"source": "SEQUENCE",  "length": 4, "name": "流水号", "scopeWith": ["CATEGORY", "MERCHANT"]}
]
```

**段类型（source）定义**：

| source 值 | 含义 | 值来源 |
|-----------|------|--------|
| `CATEGORY` | 品类/业态编码 | 创建时由前端传入，来自 base_business_type 表 |
| `MERCHANT` | 商户编码 | 创建时由前端传入，来自 merchant_info 表 |
| `DEPT` | 部门编码 | 创建时由前端传入，来自 sys_dept 表 |
| `FIXED` | 固定值 | 配置时指定，如 `fixedValue: "69"` |
| `DATE` | 日期段 | 按配置的 dateFormat 生成 |
| `SEQUENCE` | 自增序列 | 系统自动递增（必须有且仅有1个） |

**scopeWith 字段**：`SEQUENCE` 段专有，指定哪些段参与序列隔离。
上例中 `scopeWith: ["CATEGORY", "MERCHANT"]` 表示品类+商户的组合值作为 sequence_key。

#### 5.4 生成流程

```
前端调用：codeRuleService.generateNextCode("PRODUCT", context)
         context = {"CATEGORY": "01", "MERCHANT": "0001"}

生成步骤：
  1. 获取 PRODUCT 规则，解析 segments_config
  2. 遍历每个段，从 context 中取值
     ├── CATEGORY段 → "01"    （context传入）
     ├── MERCHANT段 → "0001"  （context传入）
     └── SEQUENCE段 → 自动生成
  3. 构建 sequence_key = "01_0001"（非序列段的值拼接）
  4. 原子自增序列：incrementSequence(ruleId, "01_0001") → 得到 1
  5. 格式化序列：formatSeq(1, 4) → "0001"
  6. 拼接最终编码："01" + "0001" + "0001" = "0100010001"
```

#### 5.5 API 变更

```java
// 现有（无上下文，适用于 PURE_SEQ / DATE_SEQ）
String generateNextCode(String ruleCode);

// 新增重载（带上下文，适用于 COMPOSITE）
String generateNextCode(String ruleCode, Map<String, String> context);

// 上下文示例
Map<String, String> context = new HashMap<>();
context.put("CATEGORY", "01");      // 品类编码（2位）
context.put("MERCHANT", "0001");    // 商户编码（4位）
String code = codeRuleService.generateNextCode("PRODUCT", context);
// → "0100010001"
```

#### 5.6 商品编码规则配置示例

**简单模式**（品类 + 流水）：

```json
segments_config: [
  {"source": "CATEGORY", "length": 2, "name": "品类"},
  {"source": "SEQUENCE", "length": 6, "name": "流水号", "scopeWith": ["CATEGORY"]}
]
// 示例：01 000001 → 01000001（8位纯数字）
```

**组合模式**（品类 + 商户 + 流水）：

```json
segments_config: [
  {"source": "CATEGORY", "length": 2, "name": "品类"},
  {"source": "MERCHANT", "length": 4, "name": "商户"},
  {"source": "SEQUENCE", "length": 4, "name": "流水号", "scopeWith": ["CATEGORY", "MERCHANT"]}
]
// 示例：01 0001 0001 → 0100010001（10位纯数字）
```

**完整模式**（部门 + 品类 + 商户 + 流水）：

```json
segments_config: [
  {"source": "DEPT",     "length": 2, "name": "部门"},
  {"source": "CATEGORY", "length": 2, "name": "品类"},
  {"source": "MERCHANT", "length": 4, "name": "商户"},
  {"source": "SEQUENCE", "length": 4, "name": "流水号", "scopeWith": ["DEPT", "CATEGORY", "MERCHANT"]}
]
// 示例：12 01 0001 0001 → 120100010001（12位纯数字）
```

> 所有配置在 `/system/codeRule` 页面可视化配置，运营人员可自行调整段组合和位数。

#### 5.7 SKU 编码（派生规则）

SKU 编码基于父商品编码派生，纯数字追加序号：

```
格式：{商品编码}{sku_seq}
示例：
  商品 0100010001，不拆码 → 010001000100（默认SKU，追加00）
  商品 0100010001，拆5个  → 010001000101, 010001000102, ..., 010001000105

实现：
  1. 取商品编码
  2. SELECT MAX(sku_code) WHERE product_id=? → 提取尾号 → +1
  3. 无需全局序列，商品维度的局部序号
```

#### 5.8 条码编码（可选配置）

```
规则：PRODUCT_BARCODE (PURE_SEQ，纯数字)
格式：{prefix}{seq}{check_digit}
示例：6901234567890（EAN13 标准）

场景：
  - 默认：条码手动录入（扫码枪录入或人工填写）
  - 可选：系统自动生成条码（需配置 PRODUCT_BARCODE 规则）
  - 拆码后：每个 SKU 可单独指定条码，也可复用商品条码
```

#### 5.9 编码规则总览

```
                    ┌── COMPOSITE: 品类(2)+商户(4)+流水(4)
                    │   → 0100010001（10位纯数字）
                    │   → 在 /system/codeRule 页面配置
商品管理编码体系 ────┤
                    ├── 派生：商品编码 + 2位局部序号
                    │   → 010001000101（12位纯数字）
                    │   → 商品维度自增，不走全局序列
                    │
                    └── PRODUCT_BARCODE（可选）──► EAN13 条码自动生成
```

#### 5.10 后端改动清单

| 文件 | 改动 |
|------|------|
| `SysCodeRule` 实体 | 新增 `segmentsConfig` 字段（TEXT/JSON） |
| `SysCodeRuleMapper.xml` | 新增 `segments_config` 列映射 |
| `CodeRuleServiceImpl` | 新增 `generateCompositeCode()` 方法 |
| `ICodeRuleService` 接口 | 新增 `generateNextCode(ruleCode, context)` 重载 |
| `CodeRuleController` | 新增带 context 的生成接口 |
| `MerchantProductServiceImpl` | 调用改为 `generateNextCode("PRODUCT", context)` |
| DDL | `ALTER TABLE sys_code_rule ADD segments_config TEXT` |
| 前端 `EditCodeRule.vue` | 新增 COMPOSITE 模式的段配置表单 |
| 前端 `codeRule.js` API | 新增带 context 的预览/生成接口 |

### 决策6：新增字段（不含返利率）

排除 `return_rate`，其余字段全部添加。

---

## 数据模型设计

### 1. merchant_product 表（商品主数据 - 自然属性）

**新增字段**：

| 字段名 | 数据库列名 | 类型 | 说明 |
|--------|-----------|------|------|
| full_name | `full_name` | varchar(200) | 商品全称 |
| pinyin_code | `pinyin_code` | varchar(50) | 拼音码（可自动生成） |
| article_no | `article_no` | varchar(50) | 货号 |
| barcode_type | `barcode_type` | varchar(20) | 条码类型（EAN13/CODE128/自定义等） |
| origin | `origin` | varchar(100) | 产地 |
| season | `season` | varchar(20) | 季节 |
| shelf_life_days | `shelf_life_days` | int | 保质期(天) |
| weight | `weight` | decimal(10,3) | 净重(千克) |
| color_pattern | `color_pattern` | varchar(50) | 商品花色 |
| quality_grade | `quality_grade` | varchar(20) | 质量等级 |
| texture_content | `texture_content` | varchar(100) | 质地含量 |
| customs_tax_rate | `customs_tax_rate` | decimal(5,2) | 关税税率(%) |
| consumption_tax_rate | `consumption_tax_rate` | decimal(5,2) | 消费税率(%) |
| input_tax_rate | `input_tax_rate` | decimal(5,2) | 进项税率(%) |
| output_tax_rate | `output_tax_rate` | decimal(5,2) | 销项税率(%) |
| tax_category | `tax_category` | varchar(100) | 税收分类 |
| is_bulk | `is_bulk` | tinyint(1) | 散装标记（1=是） |
| is_special_sale | `is_special_sale` | tinyint(1) | 特卖商品标记 |
| allow_decimal_qty | `allow_decimal_qty` | tinyint(1) | 允许数量小数 |
| is_fresh | `is_fresh` | tinyint(1) | 生鲜标记 |
| online_category_id | `online_category_id` | bigint | 线上商品分类ID |

**修改字段**：

| 字段名 | 变更 | 说明 |
|--------|------|------|
| product_type | LEASE/JOINT/SELF → **SINGLE/CATEGORY** | 语义修正为单品/品类 |
| barcode | 保留在商品表，同时 SKU 也有条码 | 商品级条码作为默认值 |
| sku | **废弃**（迁移到 SKU 表） | 商品不再有单一 sku 字段 |

**新增 SKU 维度定义字段**：

| 字段名 | 数据库列名 | 类型 | 说明 |
|--------|-----------|------|------|
| sku_attr1_name | `sku_attr1_name` | varchar(20) | SKU拆码维度1名称（如"色号""花色"），NULL表示不拆 |
| sku_attr2_name | `sku_attr2_name` | varchar(20) | SKU拆码维度2名称（如"尺码"），NULL表示无第二维度 |

### 2. product_sku 表（新建 - SKU 主数据）

```sql
CREATE TABLE `product_sku` (
  `id`                    bigint NOT NULL COMMENT '主键',
  `product_id`            bigint NOT NULL COMMENT '关联商品ID',
  `sku_code`              varchar(50)  NOT NULL COMMENT 'SKU编码（PRD-000001-01）',
  `sku_name`              varchar(200) DEFAULT NULL COMMENT 'SKU名称（如"色号#01"）',
  `barcode`               varchar(50)  DEFAULT NULL COMMENT 'SKU条码（可同可不同）',
  `plucode`               varchar(50)  DEFAULT NULL COMMENT 'PLU码',
  `attribute1`            varchar(50)  DEFAULT NULL COMMENT '拆码属性1值（如"#01"）',
  `attribute2`            varchar(50)  DEFAULT NULL COMMENT '拆码属性2值（如"S"）',
  `is_default`            tinyint(1)   DEFAULT 0 COMMENT '是否默认SKU',
  `is_sales_default`      tinyint(1)   DEFAULT 0 COMMENT '是否销售上报默认SKU',
  `allow_stock`           tinyint(1)   DEFAULT 1 COMMENT '是否管理库存',
  `sort_order`            int          DEFAULT 0 COMMENT '排序',
  `status`                tinyint(1)   DEFAULT 1 COMMENT '状态（1=启用 0=停用）',
  `create_by`             varchar(50)  DEFAULT NULL,
  `create_time`           datetime     DEFAULT NULL,
  `update_by`             varchar(50)  DEFAULT NULL,
  `update_time`           datetime     DEFAULT NULL,
  `deleted`               tinyint(1)   DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sku_code` (`sku_code`),
  KEY `idx_product_id` (`product_id`),
  KEY `idx_barcode` (`barcode`)
) COMMENT='商品SKU表';
```

**关系**：`merchant_product` (1) → `product_sku` (N)

**业务规则**：
- 创建商品时自动创建 1 条默认 SKU（is_default=1, is_sales_default=1）
- 不拆码场景：仅 1 条 SKU，sku_code = `{product_code}-00`
- 拆码场景：多条 SKU，sku_code = `{product_code}-01`, `-02`, ...
- 多 SKU 时，仅 1 条标记 `is_sales_default=1`（用于销售上报）

### 3. merchant_product_contract 表（合同绑定 - 不变）

保持现有结构不变。价格（retail_price, cost_price）继续留在绑定层。

未来扩展：如需 SKU 级别独立定价，可新增 `sku_id` 字段到绑定表。

### 4. merchant_sales_report 表（销售上报 - 新增字段）

| 新增字段 | 数据库列名 | 类型 | 说明 |
|---------|-----------|------|------|
| sku_id | `sku_id` | bigint | 关联 SKU ID |
| sku_name | — | — | 非数据库字段，用于展示 |

---

## 实体关系图

```
┌─────────────────────────┐       ┌──────────────────────┐
│   merchant_product      │       │     product_sku      │
│   (商品主数据 - 自然属性) │ 1───N │  (SKU拆码表)          │
│                         │       │                      │
│  product_code           │       │  sku_code            │
│  product_name / full_name│      │  sku_name            │
│  product_type           │       │  barcode             │
│   (SINGLE / CATEGORY)   │       │  plucode             │
│  category_id / brand_id │       │  attribute1          │
│  specification / unit   │       │  attribute2          │
│  origin / season        │       │  is_default          │
│  税务×4 / 标记位×4       │       │  is_sales_default    │
│  sku_attr1_name         │       │  allow_stock         │
│  sku_attr2_name         │       └──────────┬───────────┘
│  ... (20+字段)          │                  │
└───────┬────────┬────────┘                  │ sku_id
        │        │                           │
        │        │ product_id                ▼
        │        │              ┌──────────────────────┐
        │        └─────────────►│ merchant_sales_report│
        │                       │  (销售上报)           │
        │                       │  product_id (已有)    │
        │                       │  sku_id    (新增)     │
        │                       └──────────────────────┘
        │
        │ product_id + contract_id
        ▼
┌──────────────────────────────────────────────────────┐
│  merchant_product_contract（合同绑定 - 定价 & 经营属性）│
│                                                      │
│  product_id        → 商品                             │
│  contract_id       → 合同                             │
│  merchant_id       → 商户                             │
│  org_id            → 组织/渠道（北京店/上海店/线上）     │
│  commission_rate   → 扣率                             │
│  retail_price      → 零售价（本渠道定价）               │
│  cost_price        → 成本价（本渠道定价）               │
│  settlement_method → 结算方式                          │
│  is_default        → 是否默认商品                      │
│                                                      │
│  ★ 同一商品在不同 org 渠道可绑定不同合同，独立定价       │
│  ★ 价格完全由合同决定，商品/SKU 层无价格字段            │
└──────────────────────────────────────────────────────┘
```

---

## SKU 拆码流程

### 流程1：创建商品（不拆码，默认）

```
用户填写商品信息 → 保存
  → 自动创建1条默认SKU
     sku_code = PRD-000001-00
     sku_name = 默认SKU
     barcode = 继承商品条码
     is_default = 1
     is_sales_default = 1
```

### 流程2：创建商品（定义拆码维度）

```
用户填写商品信息
  → 设置 sku_attr1_name = "色号"
  → 设置 sku_attr2_name = NULL（单维度）
  → 输入色号值列表: ["#01", "#02", "#03", "#04", "#05"]
  → 自动生成5个SKU:
     PRD-000001-01  色号#01  is_default=0  is_sales_default=1
     PRD-000001-02  色号#02  is_default=0
     PRD-000001-03  色号#03  is_default=0
     PRD-000001-04  色号#04  is_default=0
     PRD-000001-05  色号#05  is_default=0
```

### 流程3：双维度拆码（服装）

```
sku_attr1_name = "花色", values = ["红","蓝","绿"]
sku_attr2_name = "尺码", values = ["S","M"]
→ 3×2 = 6个SKU:
   PRD-000001-01  红色 S
   PRD-000001-02  红色 M
   PRD-000001-03  蓝色 S
   PRD-000001-04  蓝色 M
   PRD-000001-05  绿色 S
   PRD-000001-06  绿色 M
```

### 流程4：已有商品后补拆码

```
已有商品 PRD-000001（1个默认SKU: -00）
  → 用户定义拆码维度和值
  → 删除默认SKU（-00）
  → 批量生成新SKU（-01, -02, ...）
  → 第一个SKU自动标记 is_sales_default=1
```

---

## 影响范围分析

### 后端改动

| 模块 | 改动内容 |
|------|---------|
| `MerchantProduct` 实体 | 新增 20+ 字段，修改 product_type 语义 |
| **新建** `ProductSku` 实体 | SKU 表实体类 |
| **新建** `ProductSkuMapper` | SKU 的 CRUD + 按商品查询 |
| **新建** `IProductSkuService` / `Impl` | SKU 管理逻辑、自动生成、笛卡尔积拆码 |
| **新建** `ProductSkuController` | SKU 相关接口 |
| `MerchantProductServiceImpl` | 创建商品时自动建默认 SKU；编码生成逻辑调整 |
| `ProductSaveDTO` | 扩展新增字段 + SKU 拆码参数 |
| `MerchantSalesReport` 实体 | 新增 sku_id 字段 |
| `MerchantProductMapper.xml` | 分页查询增加新字段 |
| 数据库 DDL | ALTER TABLE merchant_product + CREATE TABLE product_sku |

### 前端改动

| 模块 | 改动内容 |
|------|---------|
| `product/index.vue` | 表单字段扩展（新增 20+ 输入项）、商品类型选项修正 |
| **新建** SKU 管理组件 | SKU 列表、拆码配置弹窗、笛卡尔积预览 |
| `api/merchant/product.js` | 新增 SKU 相关接口 |
| 商品表单弹窗 | 新增 SKU 维度定义区域 + 拆码值输入 |
| 销售上报页 | product_id → sku_id 选择调整 |

### 数据迁移

| 操作 | 说明 |
|------|------|
| 现有商品补建 SKU | 为所有现有 merchant_product 记录自动创建 1 条默认 SKU |
| sku 字段迁移 | 将 merchant_product.sku 值迁移到 product_sku.sku_code |
| barcode 字段迁移 | 将 merchant_product.barcode 值复制到 product_sku.barcode |
| product_type 转换 | 现有值 LEASE/JOINT/SELF → 统一设为 SINGLE |

---

## 验收标准

1. ✅ merchant_product 表新增 ~20 个自然属性字段（不含 return_rate）
2. ✅ product_type 语义修正为 SINGLE（单品）/ CATEGORY（品类）
3. ✅ 新建 product_sku 表，支持 1:N 商品-SKU 关系
4. ✅ 创建商品时自动创建默认 SKU
5. ✅ 支持按维度自动拆码（1~2个维度，笛卡尔积生成）
6. ✅ 多 SKU 时可指定销售上报默认 SKU
7. ✅ SKU 编码按规则自动生成（PRD-XXXXXX-NN）
8. ✅ merchant_sales_report 新增 sku_id 字段
9. ✅ 现有数据自动迁移（补建默认 SKU）
10. ✅ 前端商品表单展示所有新增字段
11. ✅ 前端 SKU 管理界面（列表、拆码、编辑）
