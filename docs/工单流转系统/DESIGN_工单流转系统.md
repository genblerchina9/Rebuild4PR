# 工单流转系统 - 架构设计文档

> 创建时间: 2026-03-03
> 状态: 设计阶段

## 一、整体架构图

```mermaid
graph TB
    subgraph Frontend["前端 (Vue 3 + Element Plus)"]
        WOList[工单列表页<br>WorkOrderList]
        WODetail[工单详情页<br>WorkOrderDetail]
        WOForm[创建工单弹窗<br>WorkOrderForm]
        WODispatch[派单弹窗<br>DispatchDialog]
        WOProcess[处理记录弹窗<br>ProcessLogDialog]
        WOStats[统计面板<br>StatisticsCards]
    end

    subgraph API["后端 API 层"]
        WOCtrl[WorkOrderController<br>/api/wo/**]
        MobileCtrl[MobileWorkOrderController<br>/api/mobile/wo/**]
        PublicCtrl[PublicWorkOrderController<br>/api/public/wo/**]
    end

    subgraph Service["业务逻辑层"]
        WOService[WorkOrderService<br>工单核心逻辑]
        DispatchSvc[DispatchService<br>派单算法]
        WOLogSvc[WorkOrderLogService<br>操作日志]
    end

    subgraph Integration["集成层"]
        WFEngine[WorkflowEngine<br>审批流程]
        NotifyHelper[NotificationHelper<br>通知推送]
        WFCallback[WorkOrderWorkflowCallback<br>审批回调]
        FileUpload[FileController<br>图片上传]
    end

    subgraph Data["数据层"]
        WOTable[(wo_work_order<br>工单主表)]
        RepairTable[(wo_repair_detail<br>报修扩展)]
        LogTable[(wo_order_log<br>处理记录)]
        WOMapper[WorkOrderMapper]
        RepairMapper[RepairDetailMapper]
        LogMapper[OrderLogMapper]
    end

    Frontend --> API
    API --> Service
    Service --> Integration
    Service --> Data
    WFCallback --> WOService
```

## 二、分层设计

### 2.1 数据层

#### 工单主表 (wo_work_order)

```sql
CREATE TABLE wo_work_order (
    id                  BIGINT          PRIMARY KEY COMMENT '主键ID(雪花)',
    order_no            VARCHAR(32)     NOT NULL COMMENT '工单编号(自动生成: WO+yyyyMMdd+4位序号)',
    order_type          VARCHAR(32)     NOT NULL COMMENT '工单类型: REPAIR(报修)/INSPECTION(巡检)/OTHER(其他)',
    subtype             VARCHAR(64)     NULL     COMMENT '子类型: FACILITY/PLUMBING/ELECTRICAL/FIRE/SANITATION/OTHER',
    title               VARCHAR(200)    NOT NULL COMMENT '工单标题',
    description         TEXT            NULL     COMMENT '问题描述',
    priority            VARCHAR(16)     NOT NULL DEFAULT 'NORMAL' COMMENT '优先级: URGENT/HIGH/NORMAL/LOW',
    status              VARCHAR(32)     NOT NULL DEFAULT 'PENDING' COMMENT '工单状态',
    source              VARCHAR(32)     NOT NULL DEFAULT 'INTERNAL' COMMENT '来源: INTERNAL/MERCHANT/PUBLIC',

    -- 位置关联
    building_id         BIGINT          NULL     COMMENT '楼栋ID',
    floor_id            BIGINT          NULL     COMMENT '楼层ID',
    shop_id             BIGINT          NULL     COMMENT '铺位ID',
    location_desc       VARCHAR(200)    NULL     COMMENT '具体位置描述',

    -- 关联信息
    merchant_id         BIGINT          NULL     COMMENT '商户ID',
    contract_id         BIGINT          NULL     COMMENT '合同ID',
    renovation_id       BIGINT          NULL     COMMENT '装修记录ID',

    -- 人员信息
    creator_id          BIGINT          NULL     COMMENT '创建人ID(匿名工单为空)',
    creator_name        VARCHAR(64)     NULL     COMMENT '创建人姓名',
    creator_phone       VARCHAR(20)     NULL     COMMENT '创建人手机号(匿名工单必填)',
    assigned_to         BIGINT          NULL     COMMENT '当前处理人ID',
    assigned_name       VARCHAR(64)     NULL     COMMENT '当前处理人姓名',
    assigned_dept_id    BIGINT          NULL     COMMENT '指派部门ID',

    -- 时间信息
    deadline            DATETIME        NULL     COMMENT '截止时间',
    assigned_at         DATETIME        NULL     COMMENT '派单时间',
    accepted_at         DATETIME        NULL     COMMENT '接单时间',
    completed_at        DATETIME        NULL     COMMENT '完成时间',
    closed_at           DATETIME        NULL     COMMENT '关闭时间',

    -- 图片附件
    images              TEXT            NULL     COMMENT '图片URL列表(JSON数组)',

    -- 流程信息
    approval_instance_id BIGINT         NULL     COMMENT '审批流程实例ID',
    approval_status     VARCHAR(32)     NULL     COMMENT '审批状态: PENDING/APPROVED/REJECTED',

    -- 匿名工单
    query_code          VARCHAR(16)     NULL     COMMENT '查询码(匿名工单用，6位随机)',

    -- 公共字段
    create_by           VARCHAR(64)     NULL     COMMENT '创建人',
    create_time         DATETIME        DEFAULT CURRENT_TIMESTAMP,
    update_by           VARCHAR(64)     NULL     COMMENT '更新人',
    update_time         DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark              VARCHAR(500)    NULL     COMMENT '备注',
    deleted             TINYINT         DEFAULT 0 COMMENT '逻辑删除: 0-正常 1-删除',

    UNIQUE INDEX uk_order_no (order_no),
    INDEX idx_status (status),
    INDEX idx_assigned_to (assigned_to),
    INDEX idx_creator_id (creator_id),
    INDEX idx_shop_id (shop_id),
    INDEX idx_query_code (query_code),
    INDEX idx_create_time (create_time)
) COMMENT '工单主表';
```

#### 报修扩展表 (wo_repair_detail)

```sql
CREATE TABLE wo_repair_detail (
    id                  BIGINT          PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '工单ID',
    repair_type         VARCHAR(32)     NULL     COMMENT '维修类型: FACILITY/PLUMBING/ELECTRICAL/FIRE/SANITATION/OTHER',
    fault_location      VARCHAR(200)    NULL     COMMENT '故障具体位置',
    fault_description   TEXT            NULL     COMMENT '故障详细描述',
    repair_method       TEXT            NULL     COMMENT '维修方式/方案',
    material_cost       DECIMAL(10,2)   NULL     COMMENT '材料费用',
    labor_cost          DECIMAL(10,2)   NULL     COMMENT '人工费用',
    total_cost          DECIMAL(10,2)   NULL     COMMENT '总费用',
    repair_result       TEXT            NULL     COMMENT '维修结果描述',

    create_time         DATETIME        DEFAULT CURRENT_TIMESTAMP,
    update_time         DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted             TINYINT         DEFAULT 0,

    INDEX idx_order_id (order_id)
) COMMENT '报修单扩展表';
```

#### 处理记录表 (wo_order_log)

```sql
CREATE TABLE wo_order_log (
    id                  BIGINT          PRIMARY KEY COMMENT '主键ID',
    order_id            BIGINT          NOT NULL COMMENT '工单ID',
    action              VARCHAR(32)     NOT NULL COMMENT '操作类型: CREATE/ASSIGN/ACCEPT/PROCESS/TRANSFER/SUSPEND/RESUME/COMPLETE/VERIFY/CLOSE/REOPEN/URGE/REJECT/APPROVE',
    old_status          VARCHAR(32)     NULL     COMMENT '操作前状态',
    new_status          VARCHAR(32)     NULL     COMMENT '操作后状态',
    operator_id         BIGINT          NOT NULL COMMENT '操作人ID',
    operator_name       VARCHAR(64)     NOT NULL COMMENT '操作人姓名',
    remark              TEXT            NULL     COMMENT '备注/处理说明',
    images              TEXT            NULL     COMMENT '图片URL(JSON数组)',
    extra_data          TEXT            NULL     COMMENT '扩展数据(JSON)',

    create_time         DATETIME        DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_order_id (order_id),
    INDEX idx_operator_id (operator_id)
) COMMENT '工单处理记录表';
```

### 2.2 核心组件

#### Entity 层

| 类名 | 说明 | 关键特征 |
|------|------|---------|
| WorkOrder | 工单主实体 | @TableName("wo_work_order"), IdType.ASSIGN_ID, 逻辑删除 |
| RepairDetail | 报修扩展实体 | @TableName("wo_repair_detail"), 1:1关联工单 |
| OrderLog | 处理记录实体 | @TableName("wo_order_log"), 只追加不修改 |

#### Mapper 层

| 类名 | 说明 | 关键方法 |
|------|------|---------|
| WorkOrderMapper | 工单Mapper | selectPage(带LEFT JOIN查关联名称), selectById(详情), selectStatistics |
| RepairDetailMapper | 报修Mapper | 基础CRUD |
| OrderLogMapper | 日志Mapper | selectByOrderId |

#### Service 层

| 类名 | 说明 | 关键方法 |
|------|------|---------|
| IWorkOrderService | 工单服务接口 | createOrder, assignOrder, acceptOrder, processOrder, completeOrder, verifyOrder, closeOrder, transferOrder, suspendOrder, resumeOrder, urgeOrder, claimOrder, getPage, getDetail, getStatistics |
| IDispatchService | 派单服务接口 | manualAssign, autoAssign(轮询算法), getAvailableHandlers |
| IOrderLogService | 日志服务接口 | addLog, getLogsByOrderId |

#### Controller 层

| 类名 | 路径前缀 | 认证要求 | 说明 |
|------|---------|---------|------|
| WorkOrderController | /api/wo | 登录+权限 | 后台管理全功能API |
| MobileWorkOrderController | /api/mobile/wo | 登录(Token) | 移动端API(精简) |
| PublicWorkOrderController | /api/public/wo | 无需登录 | 顾客扫码提交+查询 |

## 三、状态机设计

### 3.1 工单状态流转

```mermaid
stateDiagram-v2
    [*] --> PENDING: 创建工单

    PENDING --> PENDING_APPROVAL: 提交审批(需审批工单)
    PENDING --> ASSIGNED: 直接派单(无需审批)
    PENDING --> POOL: 放入抢单池

    PENDING_APPROVAL --> PENDING: 审批驳回
    PENDING_APPROVAL --> ASSIGNED: 审批通过→自动派单

    POOL --> ASSIGNED: 处理人认领/管理员指派

    ASSIGNED --> PROCESSING: 处理人接单
    ASSIGNED --> PENDING: 处理人拒绝/超时未接

    PROCESSING --> SUSPENDED: 挂起(等待配件/协调)
    PROCESSING --> COMPLETED: 处理完成
    PROCESSING --> ASSIGNED: 转单给他人

    SUSPENDED --> PROCESSING: 恢复处理

    COMPLETED --> VERIFIED: 验收通过
    COMPLETED --> PROCESSING: 验收不通过→返工

    VERIFIED --> CLOSED: 归档关闭
    CLOSED --> [*]
```

### 3.2 状态定义

| 状态 | 编码 | 说明 |
|------|------|------|
| 待处理 | PENDING | 新建，等待派单或审批 |
| 待审批 | PENDING_APPROVAL | 已提交审批，等待审批结果 |
| 抢单池 | POOL | 放入公共池，等待认领 |
| 已派单 | ASSIGNED | 已指派处理人，等待接单 |
| 处理中 | PROCESSING | 处理人已接单，正在处理 |
| 已挂起 | SUSPENDED | 暂停处理(等待配件/外部协调) |
| 已完成 | COMPLETED | 处理完成，等待验收 |
| 已验收 | VERIFIED | 验收通过 |
| 已关闭 | CLOSED | 归档关闭 |

### 3.3 允许的状态转换表

```java
Map<String, List<String>> ALLOWED_TRANSITIONS = {
    "PENDING"           → ["PENDING_APPROVAL", "ASSIGNED", "POOL"],
    "PENDING_APPROVAL"  → ["PENDING", "ASSIGNED"],
    "POOL"              → ["ASSIGNED"],
    "ASSIGNED"          → ["PROCESSING", "PENDING"],
    "PROCESSING"        → ["SUSPENDED", "COMPLETED", "ASSIGNED"],
    "SUSPENDED"         → ["PROCESSING"],
    "COMPLETED"         → ["VERIFIED", "PROCESSING"],
    "VERIFIED"          → ["CLOSED"],
};
```

## 四、接口契约定义

### 4.1 后台管理 API (WorkOrderController)

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | /api/wo/page | wo:list | 分页查询(支持状态/类型/关键字/时间筛选) |
| GET | /api/wo/{id} | wo:query | 工单详情(含日志、报修扩展) |
| POST | /api/wo/create | wo:add | 创建工单 |
| PUT | /api/wo/update | wo:edit | 编辑工单(仅PENDING状态) |
| DELETE | /api/wo/{id} | wo:delete | 删除工单(仅PENDING状态) |
| POST | /api/wo/{id}/assign | wo:assign | 手动派单 |
| POST | /api/wo/{id}/auto-assign | wo:assign | 自动派单 |
| POST | /api/wo/{id}/pool | wo:assign | 放入抢单池 |
| POST | /api/wo/{id}/accept | wo:process | 接单 |
| POST | /api/wo/{id}/process | wo:process | 添加处理记录 |
| POST | /api/wo/{id}/complete | wo:process | 完成处理 |
| POST | /api/wo/{id}/verify | wo:verify | 验收 |
| POST | /api/wo/{id}/close | wo:close | 关闭归档 |
| POST | /api/wo/{id}/transfer | wo:assign | 转单 |
| POST | /api/wo/{id}/suspend | wo:process | 挂起 |
| POST | /api/wo/{id}/resume | wo:process | 恢复 |
| POST | /api/wo/{id}/urge | wo:urge | 催办 |
| POST | /api/wo/{id}/submit-approval | wo:approve | 提交审批 |
| GET | /api/wo/statistics | wo:list | 工单统计 |
| GET | /api/wo/handlers | wo:assign | 获取可派单处理人列表 |

### 4.2 移动端 API (MobileWorkOrderController)

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/mobile/wo/my-todo | 我的待办工单 |
| GET | /api/mobile/wo/my-created | 我创建的工单 |
| GET | /api/mobile/wo/my-processed | 我处理的工单 |
| GET | /api/mobile/wo/pool | 可认领的抢单池 |
| GET | /api/mobile/wo/{id} | 工单详情 |
| POST | /api/mobile/wo/create | 创建工单(拍照上传) |
| POST | /api/mobile/wo/{id}/accept | 接单 |
| POST | /api/mobile/wo/{id}/process | 添加处理记录 |
| POST | /api/mobile/wo/{id}/complete | 完成处理 |
| POST | /api/mobile/wo/{id}/claim | 认领工单 |

### 4.3 匿名 API (PublicWorkOrderController)

| 方法 | 路径 | 认证 | 说明 |
|------|------|------|------|
| POST | /api/public/wo/submit | 无 | 顾客扫码提交工单 |
| GET | /api/public/wo/query | 无 | 按查询码查询工单状态 |

### 4.4 核心 DTO/VO

**WorkOrderCreateDTO (创建)**:
```
title, orderType, subtype, description, priority,
buildingId, floorId, shopId, locationDesc,
merchantId, images[], deadline,
// 报修扩展
repairType, faultLocation, faultDescription
```

**WorkOrderAssignDTO (派单)**:
```
assignedTo, assignedDeptId, remark
```

**WorkOrderProcessDTO (处理)**:
```
remark, images[],
// 报修扩展(可选)
repairMethod, materialCost, laborCost, repairResult
```

**WorkOrderVO (列表/详情)**:
```
// 主表字段 + 关联名称
merchantName, shopName, buildingName, floorName,
assignedDeptName, creatorDeptName,
// 详情额外
repairDetail: RepairDetailVO,
logs: List<OrderLogVO>,
approvalHistory: List<ApprovalRecord> (如有审批)
```

**WorkOrderStatisticsVO (统计)**:
```
totalCount, pendingCount, processingCount, completedCount,
closedCount, overdueCount, urgentCount,
todayCreated, todayCompleted
```

## 五、数据流向图

```mermaid
sequenceDiagram
    participant U as 用户/商户
    participant C as Controller
    participant S as WorkOrderService
    participant D as DispatchService
    participant W as WorkflowEngine
    participant N as NotificationHelper
    participant DB as Database

    Note over U,DB: === 创建工单 ===
    U->>C: POST /api/wo/create
    C->>S: createOrder(dto)
    S->>DB: 生成工单编号 + 保存主表
    S->>DB: 保存报修扩展(如有)
    S->>DB: 记录CREATE日志
    S->>N: 通知物业主管(新工单)

    Note over U,DB: === 派单(手动) ===
    U->>C: POST /api/wo/{id}/assign
    C->>S: assignOrder(id, assignDTO)
    S->>DB: 更新assigned_to, status=ASSIGNED
    S->>DB: 记录ASSIGN日志
    S->>N: 通知处理人(新任务)

    Note over U,DB: === 派单(自动) ===
    U->>C: POST /api/wo/{id}/auto-assign
    C->>D: autoAssign(id)
    D->>DB: 查询可用处理人(轮询算法)
    D->>S: assignOrder(id, selectedUser)
    S->>N: 通知处理人

    Note over U,DB: === 处理完成 ===
    U->>C: POST /api/wo/{id}/complete
    C->>S: completeOrder(id, processDTO)
    S->>DB: status=COMPLETED, 保存处理记录
    S->>DB: 更新报修扩展(费用等)
    S->>N: 通知创建人(处理完成)

    Note over U,DB: === 审批流程(大修) ===
    U->>C: POST /api/wo/{id}/submit-approval
    C->>S: submitForApproval(id)
    S->>W: startProcess(WORK_ORDER, id)
    W->>DB: 创建流程实例+审批任务
    W->>N: 通知审批人
    Note right of W: 审批人操作...
    W->>S: onApproved(id) / onRejected(id)
    S->>D: 审批通过→自动派单
```

## 六、异常处理策略

| 场景 | 处理方式 |
|------|---------|
| 工单编号重复 | 雪花ID+日期+序号，极低概率冲突，冲突时重试 |
| 并发派单 | 乐观锁(version字段)或数据库行锁 |
| 审批流程异常 | WorkflowCallback中回滚状态到PENDING |
| 匿名工单滥用 | 频率限制(同一手机号/IP每小时最多5单) |
| 自动派单无可用人 | 降级为POOL状态，通知管理员 |
| 处理超时 | 定时任务检测，发送催办通知 |

## 七、通知模板设计

| 模板Key | 类型 | 场景 | 收件角色 | 通知创建人 |
|---------|------|------|---------|-----------|
| WORK_ORDER_CREATED | BUSINESS | 新工单创建 | property_supervisor | 否 |
| WORK_ORDER_ASSIGNED | BUSINESS | 工单已派单 | - | 是(通知处理人) |
| WORK_ORDER_ACCEPTED | BUSINESS | 处理人已接单 | - | 是 |
| WORK_ORDER_COMPLETED | BUSINESS | 处理完成 | property_supervisor | 是 |
| WORK_ORDER_VERIFIED | BUSINESS | 验收通过 | - | 是 |
| WORK_ORDER_URGED | SYSTEM | 催办通知 | - | 否(通知处理人) |
| WORK_ORDER_OVERDUE | SYSTEM | 超时未处理 | property_supervisor | 否 |
| WORK_ORDER_APPROVED | APPROVAL | 审批通过 | - | 是 |
| WORK_ORDER_REJECTED | APPROVAL | 审批驳回 | - | 是 |

## 八、权限设计

### 8.1 权限编码

| 权限 | 编码 | 说明 |
|------|------|------|
| 查看工单列表 | wo:list | 查看工单列表和统计 |
| 查看工单详情 | wo:query | 查看工单详情信息 |
| 创建工单 | wo:add | 创建新工单 |
| 编辑工单 | wo:edit | 编辑工单基本信息 |
| 删除工单 | wo:delete | 删除工单 |
| 派单/转单 | wo:assign | 手动派单、自动派单、转单 |
| 处理工单 | wo:process | 接单、处理、完成、挂起、恢复 |
| 验收工单 | wo:verify | 验收工单 |
| 关闭工单 | wo:close | 归档关闭 |
| 催办 | wo:urge | 发送催办通知 |
| 提交审批 | wo:approve | 提交审批流程 |

### 8.2 菜单结构

```
物业管理 (property)
├── 工单管理 (workorder)
│   ├── 工单列表 (list) - C类型
│   └── [工单详情] (detail) - 隐藏路由
```

## 九、前端组件设计

### 9.1 页面结构

```
frontend/src/views/property/workorder/
├── index.vue                          # 主容器(列表/详情切换)
├── components/
│   ├── StatisticsCards.vue           # 统计卡片(待处理/处理中/已完成/超时)
│   ├── SearchForm.vue                # 搜索表单(类型/状态/优先级/关键字/时间)
│   ├── WorkOrderTable.vue            # 工单列表表格
│   ├── WorkOrderForm.vue             # 创建/编辑弹窗
│   ├── DispatchDialog.vue            # 派单弹窗(手动/自动)
│   ├── ProcessLogDialog.vue          # 处理记录弹窗(添加日志+图片)
│   ├── VerifyDialog.vue              # 验收弹窗
│   ├── DetailPanel.vue               # 工单详情面板(基本信息+时间线)
│   └── OrderTimeline.vue             # 处理记录时间线
```

### 9.2 API 文件

```
frontend/src/api/property/workorder.js
```

### 9.3 i18n 文件

```
frontend/src/locales/zh-CN/property.js
frontend/src/locales/en-US/property.js
```

### 9.4 页面布局

```
┌─────────────────────────────────────────────────┐
│  统计卡片 (4列: 待处理/处理中/已完成/超时)         │
├─────────────────────────────────────────────────┤
│  搜索表单 (类型/状态/优先级/关键字/日期范围)       │
├─────────────────────────────────────────────────┤
│  操作按钮 (新建工单/导出)                          │
├─────────────────────────────────────────────────┤
│  工单列表表格                                     │
│  - 工单号/标题/类型/优先级/状态/创建人              │
│  - 处理人/创建时间/截止时间                         │
│  - 操作列(查看/派单/处理/验收/更多...)              │
├─────────────────────────────────────────────────┤
│  分页                                             │
└─────────────────────────────────────────────────┘

详情面板(右侧抽屉或独立页面):
┌──────────────────────┬──────────────────────────┐
│  基本信息             │  处理记录时间线           │
│  - 工单号/类型/状态   │  - CREATE: 张三 创建      │
│  - 位置/商户          │  - ASSIGN: 李四 派单      │
│  - 创建人/处理人      │  - ACCEPT: 王五 接单      │
│  - 时间信息           │  - PROCESS: 添加处理记录   │
│  - 报修扩展信息       │  - COMPLETE: 处理完成     │
│  - 图片预览           │  - VERIFY: 验收通过       │
│                      │  [图片附件]               │
├──────────────────────┴──────────────────────────┤
│  操作按钮区域                                     │
│  (根据当前状态和权限动态显示可用操作)               │
└─────────────────────────────────────────────────┘
```

## 十、与现有系统集成方案

### 10.1 工作流集成

- 创建 `WorkOrderWorkflowCallback` 实现 `WorkflowBusinessCallback`
- `getBusinessType()` 返回 `"WORK_ORDER"`
- `onApproved()`: 状态从 PENDING_APPROVAL → ASSIGNED，触发自动派单
- `onRejected()`: 状态从 PENDING_APPROVAL → PENDING
- 注册通知模板: `WORK_ORDER_APPROVED` / `WORK_ORDER_REJECTED`

### 10.2 通知集成

- 注入 `NotificationHelper`
- 在关键操作节点调用 `notify()` / `notifyUsers()`
- 新增角色 `property_supervisor`(物业主管)用于接收通知

### 10.3 文件上传集成

- 复用现有 `FileController` 的 `/api/file/upload` 接口
- 图片存储为URL列表(JSON数组格式)

### 10.4 SecurityConfig

- `/api/public/wo/**` 加入匿名访问白名单
- `/api/mobile/wo/**` 保持登录认证

## 十一、派单算法设计

### 自动派单 - 简单轮询

```
1. 查询指定部门下具有 wo:process 权限的活跃用户
2. 按用户当前处理中工单数量升序排序(负载最小优先)
3. 选择负载最小的用户作为处理人
4. 若多人负载相同，选择上次被派单时间最早的用户
5. 若无可用处理人，降级为抢单池(POOL)状态
```
