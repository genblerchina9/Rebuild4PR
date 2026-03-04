# 水电煤仪表抄表收费 — 方案设计

## 一、核心设计决策

### 1.1 与现有费用体系的关系

**决策：独立仪表领域 + 复用费用/账单/收款体系**

水电煤抄表不同于租金/物业费等合同级费用——它的金额不是合同签订时确定的，而是每月由**仪表读数差值 × 单价**动态产生。因此需要一套独立的仪表台账 + 抄表记录表来管理这个"从读数到金额"的过程。但一旦算出金额，后续的费用记录 → 账单关联 → 收款核销流程完全复用现有体系。

```
┌───────────────────────────── 新增领域 ─────────────────────────────┐
│                                                                     │
│  仪表台账(utility_meter)  →  抄表记录(utility_meter_reading)        │
│       ↓ 关联                    ↓ 用量×单价                         │
│  铺位/商户/合同              计算出费用金额                          │
│                                                                     │
└──────────────────────────────── ↓ ────────────────────────────────--┘
                                  │
                   ┌──────────────↓──────────────┐
                   │    现有费用体系（完全复用）     │
                   │                              │
                   │  contract_monthly_fee        │
                   │  (fee_source = 'METER')      │
                   │         ↓                    │
                   │  contract_payment_plan       │
                   │  (账单生成/收款/核销)          │
                   └──────────────────────────────┘
```

### 1.2 关键设计原则

| 原则 | 说明 |
|------|------|
| **仪表独立于合同** | 一块表可能在合同换签时保持不变，仪表生命周期 ≠ 合同生命周期 |
| **费用复用** | 抄表产生的费用写入 `contract_monthly_fee`（fee_source='METER'），后续账单/收款完全复用 |
| **公摊独立计算** | 公区仪表产生的费用按规则分摊到各商户，生成多条费用记录 |
| **抄表数据不可逆** | 确认后的抄表记录不可删除（只能冲正），保证审计链完整 |

---

## 二、数据库设计

### 2.1 新增表：仪表台账 `utility_meter`

```sql
CREATE TABLE utility_meter (
  id              BIGINT        PRIMARY KEY COMMENT '仪表ID',
  meter_code      VARCHAR(32)   NOT NULL COMMENT '表号（唯一编号）',
  meter_name      VARCHAR(100)  COMMENT '仪表名称（如：A栋3F-301电表）',
  meter_type      VARCHAR(20)   NOT NULL COMMENT '类型: WATER/ELECTRIC/GAS',
  meter_usage     VARCHAR(20)   NOT NULL DEFAULT 'PRIVATE' COMMENT '用途: PRIVATE(商户自用)/PUBLIC(公区公摊)',

  -- 关联
  shop_id         BIGINT        COMMENT '关联铺位ID（自用表必填）',
  contract_id     BIGINT        COMMENT '当前关联合同ID（可为空，换签时更新）',
  merchant_id     BIGINT        COMMENT '当前关联商户ID',
  building_id     BIGINT        COMMENT '所属楼栋',
  floor_id        BIGINT        COMMENT '所属楼层',

  -- 参数
  multiplier      DECIMAL(10,4) NOT NULL DEFAULT 1.0000 COMMENT '倍率（CT变比）',
  initial_reading DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '初始装表读数',
  unit_price      DECIMAL(10,4) COMMENT '单价（元/吨、元/度、元/方），null则用全局单价',
  unit            VARCHAR(20)   COMMENT '计量单位（吨/度/方）',

  -- 公摊配置（仅 meter_usage=PUBLIC 时使用）
  share_method    VARCHAR(20)   COMMENT '分摊方式: BY_AREA(按面积)/BY_USAGE(按用量)/EQUAL(均摊)',
  share_scope     VARCHAR(20)   COMMENT '分摊范围: BUILDING(整栋)/FLOOR(整层)',

  -- 状态
  status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE/SCRAPPED',
  install_date    DATE          COMMENT '装表日期',

  -- 标准字段
  deleted         TINYINT       DEFAULT 0,
  create_by       VARCHAR(64),
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64),
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark          VARCHAR(500),

  UNIQUE KEY uk_meter_code (meter_code, deleted)
) COMMENT '水电煤仪表台账';
```

### 2.2 新增表：抄表记录 `utility_meter_reading`

```sql
CREATE TABLE utility_meter_reading (
  id              BIGINT        PRIMARY KEY COMMENT '抄表记录ID',
  meter_id        BIGINT        NOT NULL COMMENT '仪表ID',
  reading_month   VARCHAR(7)    NOT NULL COMMENT '抄表月份(YYYY-MM)',

  -- 读数
  previous_reading DECIMAL(14,2) NOT NULL COMMENT '上期读数',
  current_reading  DECIMAL(14,2) NOT NULL COMMENT '本期读数',
  usage_amount     DECIMAL(14,2) NOT NULL COMMENT '用量 = (本期-上期) × 倍率',
  multiplier       DECIMAL(10,4) NOT NULL DEFAULT 1.0000 COMMENT '倍率（快照）',

  -- 计费
  unit_price       DECIMAL(10,4) NOT NULL COMMENT '单价（快照）',
  fee_amount       DECIMAL(12,2) NOT NULL COMMENT '费用 = 用量 × 单价',

  -- 关联（快照，抄表时刻的关联关系）
  shop_id          BIGINT       COMMENT '铺位ID',
  contract_id      BIGINT       COMMENT '合同ID',
  merchant_id      BIGINT       COMMENT '商户ID',
  meter_type       VARCHAR(20)  NOT NULL COMMENT '类型快照: WATER/ELECTRIC/GAS',
  meter_usage      VARCHAR(20)  NOT NULL DEFAULT 'PRIVATE' COMMENT '用途快照',

  -- 数据来源
  reading_source   VARCHAR(20)  NOT NULL DEFAULT 'MANUAL' COMMENT 'MANUAL(人工)/IMPORT(导入)/AUTO(远程)',
  reading_time     DATETIME     COMMENT '实际抄表时间',
  reader           VARCHAR(64)  COMMENT '抄表人',

  -- 异常标记
  is_abnormal      TINYINT      DEFAULT 0 COMMENT '是否异常(0否1是)',
  abnormal_reason  VARCHAR(200) COMMENT '异常原因',

  -- 状态
  status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING(待确认)/CONFIRMED(已确认)/FEE_GENERATED(已生成费用)',

  -- 费用关联
  monthly_fee_id   BIGINT       COMMENT '关联的月度费用ID（生成费用后回写）',

  -- 标准字段
  deleted          TINYINT      DEFAULT 0,
  create_by        VARCHAR(64),
  create_time      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64),
  update_time      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark           VARCHAR(500),

  UNIQUE KEY uk_meter_month (meter_id, reading_month, deleted),
  KEY idx_contract (contract_id, reading_month),
  KEY idx_shop (shop_id, reading_month)
) COMMENT '水电煤抄表记录';
```

### 2.3 新增表：能源单价配置 `utility_price_config`

```sql
CREATE TABLE utility_price_config (
  id              BIGINT        PRIMARY KEY,
  meter_type      VARCHAR(20)   NOT NULL COMMENT 'WATER/ELECTRIC/GAS',
  price_name      VARCHAR(50)   COMMENT '单价名称（如：商业用电、居民用水）',
  unit_price      DECIMAL(10,4) NOT NULL COMMENT '单价',
  unit            VARCHAR(20)   NOT NULL COMMENT '单位（吨/度/方）',
  effective_date  DATE          NOT NULL COMMENT '生效日期',
  expire_date     DATE          COMMENT '失效日期（null=长期有效）',
  is_default      TINYINT       DEFAULT 0 COMMENT '是否为该类型默认单价',

  deleted         TINYINT       DEFAULT 0,
  create_by       VARCHAR(64),
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64),
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark          VARCHAR(500)
) COMMENT '能源单价配置';
```

### 2.4 现有表复用

| 表 | 用途 | 变化 |
|----|------|------|
| `contract_monthly_fee` | 存储抄表产生的费用 | `fee_source='METER'`，`fee_item_id` 对应水/电/煤的 base_fee_item |
| `contract_payment_plan` | 账单管理 | 无改动，正常关联水电煤费用 |
| `base_fee_item` | 已有 WATER_FEE(23008)、ELEC_FEE(23009) | 新增 GAS_FEE |

---

## 三、整体架构

```
┌─────────────── 前端页面 ───────────────┐
│                                        │
│  仪表台账    抄表录入    计费与公摊     │
│  管理页面    管理页面    结算页面       │
│                                        │
└────────────────┬───────────────────────┘
                 │ API
┌────────────────↓───────────────────────┐
│            后端 Controller              │
│                                        │
│  UtilityMeterController                │
│  UtilityReadingController              │
│                                        │
├────────────────────────────────────────┤
│            后端 Service                 │
│                                        │
│  UtilityMeterService     仪表台账CRUD  │
│  UtilityReadingService   抄表+计费核心  │
│    ├─ submitReading()    录入/导入      │
│    ├─ confirmReading()   确认读数       │
│    ├─ generateFee()      生成费用       │
│    │    ↓ 写入                         │
│    │  ContractMonthlyFee               │
│    │  (fee_source='METER')             │
│    └─ calculateShare()   公摊计算       │
│                                        │
│  UtilityPriceConfigService 单价管理    │
│                                        │
├────────────────────────────────────────┤
│  复用：ContractMonthlyFeeService       │
│  复用：ContractPaymentPlanService      │
│  复用：NotificationHelper              │
└────────────────────────────────────────┘
```

---

## 四、核心业务流程

### 4.1 抄表 → 费用 → 账单 全流程

```
录入抄表数据 ─→ 异常校验 ─→ 确认抄表 ─→ 生成费用 ─→ 进入账单 ─→ 收款核销
  (PENDING)      (自动)     (CONFIRMED)  (FEE_GENERATED)
                  │
            用量突增/负值 → 标记异常 → 人工确认
```

**步骤详解：**

1. **录入**：抄表人录入本期读数（或批量导入Excel），系统自动取上期读数、算用量
2. **异常校验**：用量为负、用量突增（超上月3倍）→ 自动标记 `is_abnormal=1`
3. **确认**：管理员确认读数正确后，状态 → CONFIRMED
4. **生成费用**：按 `用量 × 单价` 算出金额，写入 `contract_monthly_fee`（fee_source='METER'）
5. **进入账单**：与其他费用一样，通过手动或自动方式关联到 `contract_payment_plan`
6. **收款核销**：复用现有收款功能

### 4.2 公摊计算流程

```
公区仪表抄表确认 → 查询分摊范围内的商户列表 → 按分摊方式计算各户份额 → 批量生成费用记录
```

**分摊方式：**
- `BY_AREA`：按商户租赁面积占总面积的比例分摊
- `BY_USAGE`：按商户自用量占该层/栋总自用量的比例分摊
- `EQUAL`：均摊（总费用 ÷ 商户数）

### 4.3 费用记录规范

写入 `contract_monthly_fee` 的字段映射：

| 字段 | 值 | 说明 |
|------|-----|------|
| contract_id | 仪表关联的合同ID | |
| fee_source | `'METER'` | **新增来源类型** |
| fee_type | `'NORMAL'` | 正常 / 公摊用 `'SHARED'`（新增） |
| fee_item_id | 23008(水)/23009(电)/新增GAS | 对应 base_fee_item |
| fee_item_name | 水费/电费/燃气费 | |
| year_month | 抄表月份 | |
| original_amount | 用量 × 单价 | |
| actual_amount | = original_amount | 无折扣/递增 |
| status | `'CONFIRMED'` | 确认后直接为CONFIRMED，可被账单关联 |
| remark | "抄表: 100→200, 用量100度" | 记录计算明细 |

---

## 五、后端接口设计

### 5.1 仪表台账 `/api/operation/utility-meter`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/page` | 分页查询（支持 meterType/status/shopCode/buildingId 筛选） | `utility:meter:list` |
| GET | `/{id}` | 详情 | `utility:meter:query` |
| POST | `/create` | 新增仪表 | `utility:meter:add` |
| PUT | `/update` | 修改仪表 | `utility:meter:edit` |
| DELETE | `/{id}` | 删除仪表（逻辑删除，需无抄表记录） | `utility:meter:remove` |
| PUT | `/{id}/bindContract` | 绑定/换绑合同 | `utility:meter:edit` |
| GET | `/by-shop/{shopId}` | 按铺位查仪表 | `utility:meter:list` |

### 5.2 抄表管理 `/api/operation/utility-reading`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/page` | 分页查询（meterType/readingMonth/status/shopCode 筛选） | `utility:reading:list` |
| GET | `/{id}` | 详情 | `utility:reading:query` |
| POST | `/submit` | 提交单条抄表（自动校验异常） | `utility:reading:add` |
| POST | `/batch-submit` | 批量录入（多块表同月） | `utility:reading:add` |
| POST | `/import` | Excel导入抄表数据 | `utility:reading:import` |
| GET | `/import-template` | 下载导入模板 | `utility:reading:import` |
| PUT | `/{id}/confirm` | 确认抄表 | `utility:reading:confirm` |
| POST | `/batch-confirm` | 批量确认 | `utility:reading:confirm` |
| POST | `/generate-fee` | 从已确认抄表生成费用 | `utility:reading:generate` |
| POST | `/batch-generate-fee` | 批量生成费用 | `utility:reading:generate` |
| POST | `/calculate-share/{readingId}` | 计算公摊并生成费用 | `utility:reading:generate` |
| GET | `/statistics` | 统计数据（待确认/已生费/异常数/本月用量汇总） | `utility:reading:list` |
| GET | `/export` | 导出抄表记录 | `utility:reading:export` |

### 5.3 单价配置 `/api/operation/utility-price`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/list` | 全部单价配置 | `utility:price:list` |
| POST | `/save` | 新增/修改单价 | `utility:price:edit` |
| DELETE | `/{id}` | 删除 | `utility:price:remove` |

---

## 六、前端页面设计

### 6.1 菜单结构

```
营运管理 (id=40)
├── 开业筹备管理
├── 销售数据管理
├── 商品管理
├── 现场管理
└── 水电煤管理 (新增)
    ├── 仪表台账      /operation/utility/meter
    ├── 抄表管理      /operation/utility/reading
    └── 单价配置      /operation/utility/price
```

### 6.2 仪表台账页面

```
┌────────────────────────────────────────────────────────┐
│  统计卡片: [总表数] [在用] [停用] [商户自用] [公区公摊]   │
├────────────────────────────────────────────────────────┤
│  搜索: [类型▾水/电/煤] [用途▾自用/公摊] [楼栋▾] [状态▾]  │
│        [铺位/商户关键字________] [搜索] [重置]            │
├────────────────────────────────────────────────────────┤
│  [+新增仪表]                                            │
├──────┬──────┬──────┬──────┬──────┬──────┬──────┬───────┤
│ 表号 │ 类型 │ 用途 │ 铺位 │ 商户 │ 倍率 │ 状态 │ 操作  │
│ M001 │ 电表 │ 自用 │ A301 │ 星巴克│ 1.0  │ 在用 │编辑删除│
│ M002 │ 水表 │ 公摊 │  -   │  -   │ 1.0  │ 在用 │编辑   │
└──────┴──────┴──────┴──────┴──────┴──────┴──────┴───────┘
```

### 6.3 抄表管理页面

```
┌────────────────────────────────────────────────────────┐
│  统计: [待确认 12] [已确认 45] [已生成费用 38] [异常 3]   │
├────────────────────────────────────────────────────────┤
│  搜索: [抄表月份▾2026-03] [类型▾] [状态▾] [关键字____]   │
│        [搜索] [重置]                                     │
├────────────────────────────────────────────────────────┤
│  [+录入抄表] [批量导入] [批量确认] [批量生成费用] [导出]  │
├──────┬──────┬──────┬──────┬──────┬──────┬──────┬───────┤
│ 月份 │ 表号 │ 铺位 │ 上期 │ 本期 │ 用量 │ 金额 │ 状态  │
│03月 │ M001 │ A301 │ 1000 │ 1150 │ 150度│ 180元│ 待确认│
│03月 │ M003 │ A302 │ 500  │ 480  │⚠-20 │  -   │ 异常  │
└──────┴──────┴──────┴──────┴──────┴──────┴──────┴───────┘
```

### 6.4 抄表录入对话框

```
┌─────────── 录入抄表数据 ──────────────┐
│                                       │
│  抄表月份:  [2026-03 ▾]              │
│  选择仪表:  [M001-A栋3F-301电表 ▾]   │
│                                       │
│  上期读数:  1000.00  (自动带出)       │
│  本期读数:  [1150.00       ]          │
│  用量:      150.00 度  (自动计算)     │
│  倍率:      1.0000                    │
│  单价:      1.20 元/度                │
│  费用:      180.00 元  (自动计算)     │
│                                       │
│  抄表时间:  [2026-03-01 ▾]           │
│  备注:      [________________]        │
│                                       │
│        [取消]  [保存]                 │
└───────────────────────────────────────┘
```

---

## 七、文件变更清单

### 7.1 数据库（新建）

| 文件 | 操作 |
|------|------|
| `sql/50_utility_meter_init.sql` | 新建 3 张表 + 单价初始数据 + GAS_FEE费用项 + 菜单权限 |

### 7.2 后端新建（约 15 个文件）

| 文件 | 说明 |
|------|------|
| `entity/UtilityMeter.java` | 仪表实体 |
| `entity/UtilityMeterReading.java` | 抄表记录实体 |
| `entity/UtilityPriceConfig.java` | 单价配置实体 |
| `mapper/UtilityMeterMapper.java` | 仪表 Mapper |
| `mapper/UtilityMeterReadingMapper.java` | 抄表 Mapper |
| `mapper/UtilityPriceConfigMapper.java` | 单价 Mapper |
| `mapper/UtilityMeterMapper.xml` | 仪表查询 XML（带关联铺位/商户） |
| `mapper/UtilityMeterReadingMapper.xml` | 抄表查询 XML |
| `service/IUtilityMeterService.java` | 仪表服务接口 |
| `service/IUtilityReadingService.java` | 抄表服务接口 |
| `service/IUtilityPriceConfigService.java` | 单价服务接口 |
| `service/impl/UtilityMeterServiceImpl.java` | 仪表服务实现 |
| `service/impl/UtilityReadingServiceImpl.java` | **核心**：抄表+计费+公摊 |
| `service/impl/UtilityPriceConfigServiceImpl.java` | 单价服务实现 |
| `controller/UtilityMeterController.java` | 仪表 API |
| `controller/UtilityReadingController.java` | 抄表 API |
| `controller/UtilityPriceConfigController.java` | 单价 API |
| `dto/ReadingImportDTO.java` | 抄表导入 DTO |
| `vo/UtilityMeterVO.java` | 仪表 VO（带铺位/商户名称） |
| `vo/UtilityReadingVO.java` | 抄表 VO |
| `vo/UtilityStatisticsVO.java` | 统计 VO |

### 7.3 后端修改

| 文件 | 变化 |
|------|------|
| `entity/ContractMonthlyFee.java` | fee_source 注释增加 `METER` |
| `notification/NotificationTemplateRegistry.java` | 注册 `METER_READING_ABNORMAL` 模板 |

### 7.4 前端新建（约 8 个文件）

| 文件 | 说明 |
|------|------|
| `api/operation/utility.js` | API 封装 |
| `views/operation/utility/meter/index.vue` | 仪表台账页面 |
| `views/operation/utility/reading/index.vue` | 抄表管理页面 |
| `views/operation/utility/reading/components/ReadingFormDialog.vue` | 抄表录入对话框 |
| `views/operation/utility/reading/components/ImportReadingDialog.vue` | 导入对话框 |
| `views/operation/utility/reading/components/ShareCalculateDialog.vue` | 公摊计算对话框 |
| `views/operation/utility/price/index.vue` | 单价配置页面 |
| `locales/zh-CN/utility.js` + `en-US/utility.js` | i18n |

---

## 八、公摊计算详细规则

### 按面积分摊 (BY_AREA)

```
商户分摊额 = 公区总费用 × (商户租赁面积 / 分摊范围内总租赁面积)

示例：
  公区电表用量 5000度 × 1.2元 = 6000元
  A301面积 100㎡, A302面积 150㎡, A303面积 250㎡ → 总 500㎡
  A301分摊 = 6000 × 100/500 = 1200元
  A302分摊 = 6000 × 150/500 = 1800元
  A303分摊 = 6000 × 250/500 = 3000元
```

### 按用量分摊 (BY_USAGE)

```
商户分摊额 = 公区总费用 × (商户自用量 / 范围内所有商户自用量总和)

前提：需要该月各商户的自用表已有抄表记录
```

### 均摊 (EQUAL)

```
商户分摊额 = 公区总费用 / 范围内有效商户数
```

**分摊范围确定：**
- `BUILDING`：查询该栋楼所有在租铺位（合同 status=ACTIVE/SIGNED）
- `FLOOR`：查询该层所有在租铺位

---

## 九、异常校验规则

| 校验项 | 规则 | 处理 |
|--------|------|------|
| 负用量 | `current_reading < previous_reading` | 标记异常，可能是换表/倒转 |
| 用量突增 | `用量 > 上月用量 × 3`（首次抄表不校验） | 标记异常，需人工确认 |
| 零用量 | `current_reading == previous_reading` | 允许，但标记提醒 |
| 读数为空 | 本期读数未填 | 拒绝提交 |

异常记录需要人工确认（添加异常原因说明）后才能进入确认状态。

---

## 十、与现有系统的集成点

### 10.1 费用体系集成

**写入时机**：抄表确认 → 点击"生成费用"或"批量生成费用"
**写入方式**：直接调用 `ContractMonthlyFeeService.addManualFee()` 或直接 insert
**fee_source**：`'METER'`（新增来源类型，前端费用录入页已按 fee_source 分类显示）

### 10.2 账单集成

生成的费用与其他手动费用一样，通过以下方式进入账单：
- 在收付计划页面"重新生成账单"时被关联
- 在费用录入页面手动选择"关联到账单"
- 新增"批量生成能源账单"功能（按月为每个商户的水电煤费用生成独立账单）

### 10.3 通知集成

注册模板 `METER_READING_ABNORMAL`：
- 异常抄表自动通知营运经理

---

## 十一、开发任务拆分

```mermaid
graph TD
    T1[T1: SQL建表+初始数据] --> T2[T2: 后端Entity+Mapper]
    T2 --> T3[T3: 仪表台账Service+Controller]
    T2 --> T4[T4: 单价配置Service+Controller]
    T3 --> T5[T5: 抄表核心Service - 录入+校验+确认+生成费用]
    T4 --> T5
    T5 --> T6[T6: 公摊计算逻辑]
    T5 --> T7[T7: 批量导入+导出]
    T5 --> T8[T8: 抄表Controller+API]
    T6 --> T8
    T7 --> T8
    T8 --> T9[T9: 前端API封装+i18n]
    T9 --> T10[T10: 仪表台账页面]
    T9 --> T11[T11: 抄表管理页面+录入对话框]
    T9 --> T12[T12: 单价配置页面]
    T11 --> T13[T13: 导入对话框+公摊对话框]
    T8 --> T14[T14: 通知模板+集成测试]
```

| 任务 | 估计复杂度 | 依赖 |
|------|-----------|------|
| T1: SQL建表 | 低 | - |
| T2: Entity+Mapper | 低 | T1 |
| T3: 仪表台账 Service+Controller | 中 | T2 |
| T4: 单价配置 Service+Controller | 低 | T2 |
| T5: 抄表核心 Service | **高** | T3, T4 |
| T6: 公摊计算 | 中 | T5 |
| T7: 导入导出 | 中 | T5 |
| T8: 抄表 Controller | 中 | T5, T6, T7 |
| T9: 前端 API + i18n | 低 | T8 |
| T10: 仪表台账页面 | 中 | T9 |
| T11: 抄表管理页面 | **高** | T9 |
| T12: 单价配置页面 | 低 | T9 |
| T13: 导入+公摊对话框 | 中 | T11 |
| T14: 通知+集成测试 | 低 | T8 |

---

## 十二、待确认问题

1. **公摊费用的账单归属**：公摊费用是合并到商户的常规月度账单中，还是单独生成一张"能源公摊账单"？
   - 建议：合并到常规账单（通过费用类型 fee_type='SHARED' 区分即可）

2. **远程自动抄表**：当前阶段是否需要实现 AUTO 数据源接口？还是先做人工录入+Excel导入，后续再对接？
   - 建议：第一期先做人工+导入，预留 reading_source='AUTO' 字段

3. **仪表换表处理**：换表时需要录入旧表最终读数和新表初始读数，是否需要单独的"换表"功能？
   - 建议：v1 暂不做，通过停用旧表+新增新表处理

4. **水电煤费用是否参与合同的费用分解**：即合同的"分解生成费用"功能是否自动生成水电煤费用？
   - 建议：不参与。水电煤费用独立于合同分解，只通过抄表产生

5. **历史查询导出**：是作为抄表管理页面的"导出"按钮，还是单独一个"历史查询"页面？
   - 建议：直接在抄表管理页面加导出+日期范围筛选即可，无需单独页面
