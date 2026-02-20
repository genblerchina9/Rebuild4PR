# DESIGN - 招商管理全流程系统架构设计

## 一、整体架构图

```mermaid
graph TB
    subgraph 前端层["前端 (Vue 3 + Element Plus)"]
        subgraph 招商管理菜单
            WB[招商工作台]
            BP[业态规划]
            BR[品牌管理]
            PL[模拟落位]
            NG[招商洽谈]
            IT[招商意向]
            PO[招商政策]
            MI[商户管理]
            MP[招商计划]
            MT[招商任务]
        end
        subgraph 合同管理菜单
            CT[租赁合同]
        end
        subgraph 营运管理菜单
            RN[装修管理]
            FM[现场管理]
        end
    end

    subgraph 后端层["后端 (Spring Boot 3.2)"]
        subgraph Controllers
            MWC[MerchantWorkbenchController]
            BPC[BusinessPlanController]
            MBC[MerchantBrandController]
            PLC[PlacementController]
            MNC[MerchantNegotiationController]
            MIC[MerchantIntentionController]
            MPC[MerchantPolicyController]
            MCC[MerchantContractController]
            RNC[RenovationController]
        end
        subgraph Services
            BWS[BusinessPlanService]
            PLS[PlacementService]
            RNS[RenovationService]
            EXS[已有Service层]
        end
    end

    subgraph 数据层["数据库 (MySQL 8.0)"]
        DB1[org_business_ratio]
        DB2[floor_business_ratio]
        DB3[merchant_brand]
        DB4[merchant_intention]
        DB5[merchant_negotiation]
        DB6[merchant_contract]
        DB7[merchant_renovation - 新增]
        DB8[asset_shop]
    end

    WB --> MWC
    BP --> BPC
    BR --> MBC
    PL --> PLC
    NG --> MNC
    IT --> MIC
    PO --> MPC
    CT --> MCC
    RN --> RNC

    BPC --> BWS
    PLC --> PLS
    RNC --> RNS

    BWS --> DB1
    BWS --> DB2
    PLS --> DB4
    PLS --> DB8
    RNS --> DB7
```

---

## 二、新增/修改模块详细设计

### 2.1 菜单注册（数据库SQL）

需要为已有页面注册菜单 + 新建页面注册菜单：

```
招商管理 (1200)
├── 1210 招商工作台    workbench           merchant/workbench/index    新增菜单
├── 1211 业态规划      business-plan       merchant/businessPlan/index 新增页面+菜单
├── 1201 品牌管理      brand               merchant/brand/index        已有
├── 1212 模拟落位      placement           merchant/placement/index    新增页面+菜单
├── 1213 招商洽谈      negotiation         merchant/negotiation/index  新增菜单
├── 1214 招商意向      intention           merchant/intention/index    新增菜单
├── 1203 招商政策      policy              merchant/policy/index       已有
├── 1202 商户管理      info                merchant/info/index         已有
├── 1215 招商计划      plan                merchant/plan/index         新增菜单
├── 1216 招商任务      task                merchant/task/index         新增菜单

营运管理 (1400)
├── 1410 装修管理      renovation          operation/renovation/index  新增页面+菜单
├── 1401 现场管理      field               operation/field/index       已有
```

菜单排序设计（按业务流程顺序）：

| orderNum | 菜单 | 说明 |
|----------|------|------|
| 0 | 招商工作台 | 全局入口，放首位 |
| 1 | 业态规划 | 流程第一步 |
| 2 | 品牌管理 | 品牌库支撑 |
| 3 | 模拟落位 | 规划落位 |
| 4 | 招商洽谈 | 洽谈跟进 |
| 5 | 招商意向 | 意向管理 |
| 6 | 招商政策 | 条件配置 |
| 7 | 商户管理 | 商户档案 |
| 8 | 招商计划 | 计划管理 |
| 9 | 招商任务 | 任务执行 |

---

### 2.2 业态规划独立页面

#### 页面结构

```
业态规划页面 (merchant/businessPlan/index.vue)
├── 顶部标签页切换
│   ├── Tab1: 项目业态规划 (L1 - 组织级)
│   │   ├── 统计卡片区：总面积、已规划面积、规划覆盖率
│   │   ├── 业态比例配置表格（一级业态、目标比例、目标面积、当前比例、偏差）
│   │   ├── 饼图可视化（目标比例分布）
│   │   └── 操作：编辑比例、提交审批、查看审批状态
│   └── Tab2: 楼层业态分配 (L2 - 楼层级)
│       ├── 楼层选择下拉
│       ├── 当前楼层二级业态分配表格
│       ├── 操作：批量保存、刷新统计、重置
│       └── 已有 BusinessPlanningPanel 组件可复用
```

#### 后端接口

复用已有接口，无需新增：
- `GET /api/org-business-ratio/list` - 获取组织级业态比例
- `POST /api/org-business-ratio/batch-save` - 批量保存
- `GET /api/floor-business-ratio/list` - 获取楼层业态比例
- `POST /api/floor-business-ratio/batch-save` - 批量保存

#### 数据模型

复用已有：
- `org_business_ratio` 表（组织级）
- `floor_business_ratio` 表（楼层级）

---

### 2.3 模拟落位独立页面

#### 业务定义

"模拟落位"= 将意向品牌预分配到铺位上，形成落位方案，用于汇报和招商目标制定。

与"招商意向"的关系：
- **招商意向**：侧重意向记录管理（品牌、租金条件、状态跟踪）
- **模拟落位**：侧重铺位视角的品牌落位方案（哪个铺位放什么品牌）

#### 页面结构

```
模拟落位页面 (merchant/placement/index.vue)
├── 顶部统计卡片
│   ├── 铺位总数 / 已落位 / 落位率
│   ├── 主力店落位 / 次主力店落位 / 散铺落位
│   └── 按业态落位率
├── 筛选栏
│   ├── 楼层筛选
│   ├── 业态筛选
│   ├── 落位状态（全部/已落位/未落位）
│   └── 品牌等级筛选
├── 主体区域（双栏布局）
│   ├── 左侧：铺位落位表格
│   │   ├── 铺位编号
│   │   ├── 楼层
│   │   ├── 面积
│   │   ├── 规划业态
│   │   ├── 落位品牌（意向品牌名称，空=未落位）
│   │   ├── 品牌等级
│   │   ├── 意向状态
│   │   └── 操作：落位/更换品牌/清空落位/查看详情
│   └── 右侧：品牌候选列表（可折叠）
│       ├── 按业态分组的可选品牌
│       ├── 品牌面积匹配标识
│       └── 快速创建意向操作
├── 底部操作栏
│   └── 跳转工作台查看可视化效果
```

#### 后端接口

```
GET  /api/merchant/placement/overview       获取落位概览统计
GET  /api/merchant/placement/list           获取铺位落位列表（含意向品牌信息）
POST /api/merchant/placement/assign         为铺位分配品牌（创建意向）
PUT  /api/merchant/placement/replace/{id}   更换铺位品牌
DELETE /api/merchant/placement/clear/{id}   清空铺位落位（取消意向）
GET  /api/merchant/placement/candidates     获取候选品牌列表（按业态/面积匹配）
```

#### 实现方式

模拟落位的核心数据来自 `merchant_intention`（意向表）和 `asset_shop`（铺位表）的关联查询：
- 铺位上有活跃意向 = 已落位
- 铺位上无活跃意向 = 未落位
- 落位操作 = 创建一条新意向记录（关联铺位+品牌）

新增 `PlacementController` + `PlacementService`，内部调用已有的 `MerchantIntentionService` 和 `AssetShopService`。

---

### 2.4 装修管理

#### 数据模型（新建表）

```sql
CREATE TABLE merchant_renovation (
    id BIGINT NOT NULL COMMENT '主键',
    contract_id BIGINT NOT NULL COMMENT '关联合同ID',
    shop_id BIGINT NOT NULL COMMENT '关联铺位ID',
    brand_id BIGINT COMMENT '关联品牌ID',
    merchant_id BIGINT COMMENT '关联商户ID',

    -- 装修申请
    apply_date DATE COMMENT '申请日期',
    planned_start_date DATE COMMENT '计划开工日期',
    planned_end_date DATE COMMENT '计划完工日期',
    renovation_description TEXT COMMENT '装修描述',

    -- 进场许可
    permit_date DATE COMMENT '许可进场日期',
    permit_by BIGINT COMMENT '许可人',

    -- 竣工验收
    actual_end_date DATE COMMENT '实际完工日期',
    acceptance_date DATE COMMENT '验收日期',
    acceptance_by BIGINT COMMENT '验收人',
    acceptance_result VARCHAR(20) COMMENT '验收结果：PASS/REJECT/PENDING',
    acceptance_remark TEXT COMMENT '验收备注',

    -- 状态
    status VARCHAR(20) NOT NULL DEFAULT 'APPLIED' COMMENT '状态：APPLIED/PERMITTED/IN_PROGRESS/COMPLETED/ACCEPTED/REJECTED',

    -- 附件（JSON数组存储）
    attachments TEXT COMMENT '附件列表JSON',

    -- 审计字段
    create_by BIGINT COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by BIGINT COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted INT DEFAULT 0,
    PRIMARY KEY (id)
) COMMENT='装修管理';
```

#### 状态流转

```
APPLIED（已申请）→ PERMITTED（已许可）→ IN_PROGRESS（装修中）→ COMPLETED（已完工）→ ACCEPTED（验收通过）
                                                                                    ↘ REJECTED（验收不通过）→ 重新整改 → COMPLETED
```

#### 页面结构

```
装修管理页面 (operation/renovation/index.vue)
├── 统计卡片：待审核 / 装修中 / 待验收 / 已完成
├── 筛选栏：状态、楼层、品牌、时间范围
├── 表格列表
│   ├── 铺位编号、品牌名称、商户名称
│   ├── 申请日期、计划工期
│   ├── 状态标签（彩色tag）
│   └── 操作：审核许可 / 确认进场 / 竣工验收 / 查看详情
├── 详情弹窗
│   ├── 基本信息（合同、铺位、品牌关联）
│   ├── 时间线（申请→许可→进场→完工→验收）
│   └── 附件列表
```

#### 后端接口

```
GET    /api/merchant/renovation/list         列表查询（分页+筛选）
GET    /api/merchant/renovation/{id}         详情
POST   /api/merchant/renovation              创建装修申请
PUT    /api/merchant/renovation/permit/{id}  审批许可
PUT    /api/merchant/renovation/start/{id}   确认进场
PUT    /api/merchant/renovation/complete/{id} 标记完工
PUT    /api/merchant/renovation/accept/{id}  竣工验收
GET    /api/merchant/renovation/statistics   统计数据
```

---

### 2.5 招商进度状态增强

#### 洽谈进度状态对齐PRD

当前洽谈状态需扩展为：

| 状态码 | 中文 | PRD对应 |
|--------|------|---------|
| NOT_CONTACTED | 未接触 | 未接触 |
| INITIAL_CONTACT | 初步接洽 | 初步接洽 |
| QUOTING | 报价中 | 报价中 |
| INTENTION_CLEAR | 意向明确 | 意向明确 |
| PENDING_SIGN | 待签约 | 待签约 |
| ABANDONED | 已放弃 | 已放弃 |

#### 工作台招商进度图层增强

当前进度图层颜色映射扩展（增加装修中状态）：

```javascript
colors: {
  ENTERED: { color: '#67C23A', label: '已开业' },      // 原已入驻→改名已开业
  RENOVATING: { color: '#F39C12', label: '装修中' },    // 新增
  SIGNED: { color: '#409EFF', label: '已签约' },
  ACTIVE: { color: '#E6A23C', label: '意向中' },
  NEGOTIATING: { color: '#F9C74F', label: '洽谈中' },
  RESERVED: { color: '#9B59B6', label: '预留' },
  MAINTENANCE: { color: '#F56C6C', label: '维修中' },
  VACANT: { color: '#909399', label: '待招商' }
}
```

进度状态计算逻辑（后端）：
```
if 铺位有装修记录且status=ACCEPTED且有开业记录 → ENTERED
else if 铺位有装修记录且status in (PERMITTED,IN_PROGRESS,COMPLETED) → RENOVATING
else if 铺位有生效合同 → SIGNED
else if 铺位有活跃意向 → ACTIVE
else if 铺位有洽谈记录 → NEGOTIATING
else if 铺位status=RESERVED → RESERVED
else if 铺位status=MAINTENANCE → MAINTENANCE
else → VACANT
```

---

### 2.6 工作台与独立页面的联动设计

#### 工作台快捷入口

工作台右侧面板增加"快速跳转"区域：

```
资产详情面板
├── 基本信息
├── 生命周期时间线
├── 快捷操作（现有右键菜单操作）
└── 相关页面跳转（新增）
    ├── → 查看业态规划
    ├── → 查看落位方案
    ├── → 洽谈记录列表
    ├── → 意向详情
    ├── → 合同详情
    └── → 装修进度
```

#### 各独立页面到工作台的跳转

各列表页面的操作列增加"在工作台中查看"按钮，点击后跳转到工作台并定位到对应铺位。

路由参数设计：
```
/merchant/workbench?shopId=xxx&layer=PROGRESS
```

---

### 2.7 合同附件管理

#### 数据模型

在 `merchant_contract` 表增加附件字段：

```sql
ALTER TABLE merchant_contract ADD COLUMN attachments TEXT COMMENT '附件列表JSON';
```

附件JSON格式：
```json
[
  { "name": "租赁合同.pdf", "url": "/uploads/xxx.pdf", "size": 1024000, "uploadTime": "2026-02-14" }
]
```

#### 文件上传接口

复用已有的文件上传机制（如有），或新增：
```
POST /api/file/upload  通用文件上传
```

---

### 2.8 品牌字段扩展

在 `merchant_brand` 表增加字段：

```sql
ALTER TABLE merchant_brand ADD COLUMN min_area DECIMAL(10,2) COMMENT '最小面积需求(㎡)';
ALTER TABLE merchant_brand ADD COLUMN max_area DECIMAL(10,2) COMMENT '最大面积需求(㎡)';
ALTER TABLE merchant_brand ADD COLUMN need_exhaust TINYINT DEFAULT 0 COMMENT '是否需要排烟(0否1是)';
ALTER TABLE merchant_brand ADD COLUMN need_power TINYINT DEFAULT 0 COMMENT '是否需要独立电表(0否1是)';
ALTER TABLE merchant_brand ADD COLUMN power_demand VARCHAR(50) COMMENT '电量需求(如:50KW)';
ALTER TABLE merchant_brand ADD COLUMN rent_tolerance DECIMAL(10,2) COMMENT '租金承受力(元/㎡/月)';
```

---

## 三、数据流向图

```mermaid
flowchart LR
    subgraph 规划阶段
        A[业态规划] -->|设置业态比例| B[楼层业态分配]
        B -->|业态信息| C[铺位业态标注]
    end

    subgraph 落位阶段
        D[品牌库] -->|选择品牌| E[模拟落位]
        C -->|铺位+业态| E
        E -->|创建意向| F[招商意向]
    end

    subgraph 洽谈阶段
        F -->|跟进| G[招商洽谈]
        G -->|状态更新| F
    end

    subgraph 签约阶段
        F -->|意向结转| H[租赁合同]
        H -->|审批| I[合同生效]
    end

    subgraph 运营阶段
        I -->|触发| J[装修申请]
        J -->|审核| K[装修进场]
        K -->|验收| L[竣工验收]
        L -->|确认| M[正式开业]
    end

    subgraph 退场
        M -->|到期/撤场| N[商户退场]
        N -->|铺位释放| C
    end

    style A fill:#409EFF,color:white
    style E fill:#E6A23C,color:white
    style H fill:#67C23A,color:white
    style J fill:#F56C6C,color:white
    style M fill:#9B59B6,color:white
```

---

## 四、新增文件清单

### 4.1 后端新增

```
backend/src/main/java/com/mallmanagesystem/
├── controller/
│   ├── PlacementController.java          模拟落位Controller
│   └── RenovationController.java         装修管理Controller
├── service/
│   ├── IPlacementService.java            模拟落位Service接口
│   ├── IRenovationService.java           装修管理Service接口
│   └── impl/
│       ├── PlacementServiceImpl.java     模拟落位Service实现
│       └── RenovationServiceImpl.java    装修管理Service实现
├── entity/
│   └── MerchantRenovation.java           装修管理实体
├── mapper/
│   └── MerchantRenovationMapper.java     装修管理Mapper
├── vo/
│   ├── PlacementOverviewVO.java          落位概览VO
│   ├── PlacementListVO.java              落位列表VO
│   └── RenovationStatisticsVO.java       装修统计VO
```

### 4.2 前端新增

```
frontend/src/views/merchant/
├── businessPlan/
│   └── index.vue                         业态规划独立页面
├── placement/
│   └── index.vue                         模拟落位独立页面

frontend/src/views/operation/
├── renovation/
│   └── index.vue                         装修管理独立页面

frontend/src/api/merchant/
├── placement.js                          模拟落位API
├── renovation.js                         装修管理API
```

### 4.3 数据库SQL

```
backend/src/main/resources/sql/
├── 23_merchant_menu_extend.sql           菜单注册SQL
├── 24_merchant_renovation.sql            装修管理建表SQL
├── 25_merchant_brand_extend.sql          品牌字段扩展SQL
├── 26_contract_attachments.sql           合同附件字段SQL
```

### 4.4 修改文件

```
前端修改：
├── frontend/src/config/merchantWorkbench.js    进度图层状态扩展
├── frontend/src/views/merchant/workbench/
│   ├── components/MerchantPanel.vue            增加页面跳转链接
│   └── components/StatisticsCharts.vue         统计增强（可选）
├── frontend/src/views/merchant/brand/index.vue 品牌表单字段增加
├── frontend/src/views/merchant/contract/       合同附件功能

后端修改：
├── MerchantWorkbenchServiceImpl.java           进度状态计算增强
├── MerchantBrand.java                          品牌实体字段增加
├── MerchantContract.java                       合同附件字段增加
├── MerchantBrandController.java                品牌接口调整
```

---

## 五、接口契约定义

### 5.1 模拟落位接口

#### GET /api/merchant/placement/overview
```json
// Response
{
  "code": 200,
  "data": {
    "totalShops": 120,
    "placedShops": 85,
    "placementRate": 70.83,
    "byType": {
      "anchor": { "total": 5, "placed": 4 },
      "subAnchor": { "total": 15, "placed": 12 },
      "standard": { "total": 100, "placed": 69 }
    },
    "byBusinessType": [
      { "name": "零售", "total": 40, "placed": 30, "rate": 75.0 },
      { "name": "餐饮", "total": 35, "placed": 28, "rate": 80.0 }
    ]
  }
}
```

#### GET /api/merchant/placement/list
```json
// Request: ?floorId=xxx&businessType=xxx&placementStatus=PLACED&page=1&pageSize=20
// Response
{
  "code": 200,
  "data": {
    "records": [
      {
        "shopId": "xxx",
        "shopCode": "1F-01",
        "floorName": "1F",
        "area": 120.5,
        "businessTypeName": "零售-女装",
        "placementStatus": "PLACED",
        "brandName": "ZARA",
        "brandLevel": "INTERNATIONAL",
        "intentionId": "xxx",
        "intentionStatus": "ACTIVE",
        "intentionCreateTime": "2026-02-10"
      }
    ],
    "total": 120
  }
}
```

#### POST /api/merchant/placement/assign
```json
// Request
{
  "shopId": "xxx",
  "brandId": "xxx",
  "rentType": "FIXED",
  "monthlyRent": 150.00,
  "leaseTerm": 36,
  "remark": "模拟落位-主力店优先"
}
// Response
{
  "code": 200,
  "data": { "intentionId": "xxx" },
  "msg": "落位成功"
}
```

### 5.2 装修管理接口

#### POST /api/merchant/renovation
```json
// Request
{
  "contractId": "xxx",
  "shopId": "xxx",
  "brandId": "xxx",
  "merchantId": "xxx",
  "plannedStartDate": "2026-03-01",
  "plannedEndDate": "2026-04-30",
  "renovationDescription": "品牌形象装修"
}
```

#### PUT /api/merchant/renovation/accept/{id}
```json
// Request
{
  "acceptanceResult": "PASS",
  "acceptanceRemark": "装修质量合格，验收通过"
}
```

---

## 六、异常处理策略

| 场景 | 处理方式 |
|------|----------|
| 铺位已有活跃意向，再次落位 | 提示"该铺位已有意向品牌XXX，是否替换？" |
| 模拟落位时品牌面积不匹配 | 警告提示但不阻止操作（模拟阶段允许灵活调整） |
| 装修申请但无生效合同 | 拒绝操作，提示"需先完成合同签约" |
| 竣工验收不通过 | 状态回退到IN_PROGRESS，要求整改后重新提交 |
| 合同审批被驳回 | 状态回退到DRAFT，通知创建人修改重提 |
| 意向超过有效期 | 定时任务检查，自动标记为EXPIRED |
