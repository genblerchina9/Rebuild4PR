# 工单流转系统 - 需求对齐文档

> 创建时间：2026-03-03
> 状态：对齐阶段

## 一、项目上下文分析

### 1.1 现有系统架构

| 组件 | 技术方案 | 可复用程度 |
|------|---------|-----------|
| 工作流引擎 | 自研轻量级（基于 LogicFlow JSON） | ⭐⭐⭐⭐⭐ 完全复用 |
| 通知系统 | 模板驱动 + 异步事件 | ⭐⭐⭐⭐⭐ 完全复用 |
| 用户权限 | RBAC（用户-角色-部门） | ⭐⭐⭐⭐⭐ 完全复用 |
| 装修管理 | 状态机 + 进度记录 | ⭐⭐⭐⭐ 可复用模式 |
| 前端框架 | Vue3 + Element Plus + VxeTable | ⭐⭐⭐⭐⭐ 完全复用 |

### 1.2 技术栈约束

- **后端**：Java 8 + Spring Boot + MyBatis-Plus
- **前端**：Vue 3 + Element Plus + VxeTable
- **数据库**：MySQL 8.0
- **工作流**：自研轻量级引擎（LogicFlow JSON 格式）

### 1.3 现有相关模块

1. **装修管理（Renovation）**：已具备施工进度记录、整改流程
2. **招商任务（MerchantTask）**：任务分配、进度跟踪
3. **工作流任务（WfTask）**：审批流转、状态管理

---

## 二、原始需求理解

### 2.1 业务场景

| 场景 | 描述 | 典型流程 |
|------|------|---------|
| **物业报事报修** | 商户/员工报告设施故障、卫生问题等 | 提交 → 派单 → 处理 → 验收 → 归档 |
| **日常巡检** | 物业人员定期检查设施、安全、卫生等 | 创建计划 → 执行巡检 → 记录问题 → 跟踪整改 |
| **装修监督** | 装修期间的施工检查、整改跟踪 | 已有基础 → 可扩展增强 |

### 2.2 核心目标

- **前后台协作**：后端管理系统 + 移动端（物业App/小程序）
- **工单流转**：支持派单、转单、挂起、催办等操作
- **流程可配置**：不同工单类型有不同的处理流程
- **数据闭环**：工单全生命周期可追溯

---

## 三、需求边界确认

### 3.1 本期范围（包含）

- [x] 工单基础管理（创建、查询、更新、删除）
- [x] 工单状态流转（状态机设计）
- [x] 工单分配与派单
- [x] 工单处理记录（处理日志、照片）
- [x] 基础通知（派单通知、催办通知、完成通知）
- [x] 与现有工作流引擎集成
- [x] 移动端 API 支持（RESTful 接口）

### 3.2 本期范围（不包含）

- [ ] 移动端 App/小程序前端开发（仅提供 API）
- [ ] SLA 超时自动升级
- [ ] 工单评价与满意度调查
- [ ] 复杂的工单统计分析报表
- [ ] 外部系统集成（如第三方物业系统）
- [ ] 语音/视频工单

---

## 四、疑问澄清（待确认）

### 4.1 工单类型设计

**问题 1：工单类型如何划分？**

| 方案 | 说明 | 优缺点 |
|------|------|--------|
| **A. 单表多类型** | 一个 WorkOrder 表，通过 type 字段区分 | 简单，但字段冗余 |
| **B. 多表继承** | 基础表 + 扩展表（报修单、巡检单等） | 清晰，但查询复杂 |
| **C. 完全独立** | 每种工单独立表和流程 | 最清晰，但重复代码多 |

**建议**：方案 B（基础表 + 扩展表），复用核心字段，扩展特定字段。

---

**问题 2：报修单的细分类型有哪些？**

初步梳理：
- 设施维修（照明、空调、电梯等）
- 水电问题（漏水、停电等）
- 消防安全
- 环境卫生
- 其他

**待确认**：是否需要更细的分类？是否需要关联具体设施设备？

---

**问题 3：巡检单的设计模式？**

| 模式 | 说明 | 适用场景 |
|------|------|---------|
| **计划驱动** | 先创建巡检计划，定期生成巡检任务 | 正式物业管理 |
| **临时巡检** | 随时创建巡检单，无固定计划 | 灵活场景 |
| **混合模式** | 支持计划+临时 | 功能最全 |

**待确认**：需要哪种模式？

---

### 4.2 流程设计

**问题 4：工单流程复杂度？**

| 流程类型 | 说明 | 示例 |
|---------|------|------|
| **简单流转** | 提交 → 派单 → 处理 → 完成 | 小修小补 |
| **审批流转** | 需要审批后才能处理 | 大修、外包 |
| **整改流转** | 处理后需复查，不合格需整改 | 装修监督 |

**待确认**：
- 哪些工单类型需要审批？
- 是否需要支持多级审批？
- 整改流程是否复用装修管理的模式？

---

**问题 5：派单模式？**

| 模式 | 说明 |
|------|------|
| **手动派单** | 管理员选择处理人 |
| **自动派单** | 按规则自动分配（轮询、技能匹配等） |
| **抢单模式** | 处理人主动认领 |

**待确认**：需要支持哪些派单模式？

---

### 4.3 移动端支持

**问题 6：移动端 API 需求？**

基础 API 清单：
- [ ] 工单列表（我的待办、我创建的、我处理的）
- [ ] 工单详情
- [ ] 创建工单（拍照上传）
- [ ] 更新工单状态
- [ ] 添加处理记录（拍照、备注）
- [ ] 接收通知

**待确认**：
- 移动端用户是否与后台用户同一套？（物业员工用同一账号？）
- 是否需要支持商户提交报修？（C端用户）

---

### 4.4 数据模型

**问题 7：工单关联关系？**

```
WorkOrder（工单）
├── 关联铺位（shopId）？
├── 关联商户（merchantId）？
├── 关联装修（renovationId）？
├── 关联设施（assetId）？
└── 关联巡检计划（planId）？
```

**待确认**：需要支持哪些关联关系？

---

**问题 8：处理记录的粒度？**

| 粒度 | 字段示例 |
|------|---------|
| **状态变更** | 时间、操作人、旧状态、新状态 |
| **完整日志** | + 备注、照片、位置、处理时长 |

**待确认**：是否需要记录位置信息（GPS）？是否需要计算处理时长？

---

### 4.5 权限设计

**问题 9：角色权限划分？**

初步梳理：
| 角色 | 权限 |
|------|------|
| 普通员工 | 创建工单、查看自己的工单 |
| 物业人员 | 处理工单、更新状态 |
| 物业主管 | 派单、转单、督办、统计 |
| 营运人员 | 查看相关工单、协助协调 |
| 系统管理员 | 全部权限 |

**待确认**：角色是否需要调整？是否需要按部门隔离数据？

---

## 五、技术方案预判

### 5.1 数据库设计（初步）

```sql
-- 工单主表
CREATE TABLE wo_work_order (
    id BIGINT PRIMARY KEY,
    order_no VARCHAR(32) COMMENT '工单编号',
    order_type VARCHAR(32) COMMENT '工单类型：REPAIR/INSPECTION/RECTIFICATION',
    subtype VARCHAR(32) COMMENT '子类型',
    title VARCHAR(200) COMMENT '标题',
    description TEXT COMMENT '描述',
    priority VARCHAR(16) COMMENT '优先级：HIGH/MEDIUM/LOW',
    status VARCHAR(32) COMMENT '状态',
    urgency_level VARCHAR(16) COMMENT '紧急程度',

    -- 关联信息
    shop_id BIGINT COMMENT '铺位ID',
    merchant_id BIGINT COMMENT '商户ID',
    building_id BIGINT COMMENT '楼栋ID',
    floor_id BIGINT COMMENT '楼层ID',

    -- 人员信息
    creator_id BIGINT COMMENT '创建人',
    assigned_to BIGINT COMMENT '当前处理人',
    assigned_dept_id BIGINT COMMENT '指派部门',

    -- 时间信息
    deadline DATETIME COMMENT '截止时间',
    completed_at DATETIME COMMENT '完成时间',

    -- 流程信息
    workflow_instance_id BIGINT COMMENT '工作流实例ID',

    -- 扩展信息
    extra_data JSON COMMENT '扩展字段',

    created_at DATETIME,
    updated_at DATETIME,
    deleted TINYINT DEFAULT 0
);

-- 工单处理记录
CREATE TABLE wo_order_log (
    id BIGINT PRIMARY KEY,
    order_id BIGINT COMMENT '工单ID',
    action VARCHAR(32) COMMENT '操作类型',
    old_status VARCHAR(32) COMMENT '原状态',
    new_status VARCHAR(32) COMMENT '新状态',
    operator_id BIGINT COMMENT '操作人',
    remark TEXT COMMENT '备注',
    images JSON COMMENT '图片',
    location VARCHAR(100) COMMENT '位置信息',
    created_at DATETIME
);

-- 报修单扩展表
CREATE TABLE wo_repair_order (
    id BIGINT PRIMARY KEY,
    order_id BIGINT COMMENT '工单ID',
    repair_type VARCHAR(32) COMMENT '维修类型',
    asset_id BIGINT COMMENT '设施ID',
    fault_location VARCHAR(200) COMMENT '故障位置',
    fault_description TEXT COMMENT '故障描述',
    repair_method TEXT COMMENT '维修方式',
    material_cost DECIMAL(10,2) COMMENT '材料费用',
    labor_cost DECIMAL(10,2) COMMENT '人工费用'
);

-- 巡检单扩展表
CREATE TABLE wo_inspection_order (
    id BIGINT PRIMARY KEY,
    order_id BIGINT COMMENT '工单ID',
    plan_id BIGINT COMMENT '巡检计划ID',
    inspection_type VARCHAR(32) COMMENT '巡检类型',
    inspection_route VARCHAR(200) COMMENT '巡检路线',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    checklist_result JSON COMMENT '检查项结果'
);
```

### 5.2 与现有系统集成

```
工单系统
├── 复用 WorkflowEngine（审批流程）
├── 复用 NotificationHelper（通知推送）
├── 复用 WfTask（待办任务）
└── 扩展装修模块（装修监督工单）
```

### 5.3 API 设计原则

- 后台 API：`/api/wo/...`（需要登录认证）
- 移动端 API：`/api/mobile/wo/...`（Token 认证）
- 统一响应格式：`Result<T>`

---

## 六、下一步

等待用户确认以下关键问题后，进入 **Architect（架构设计）阶段**：

1. 工单类型设计方案（单表/多表/继承）
2. 报修单细分类型
3. 巡检单设计模式（计划驱动/临时/混合）
4. 流程复杂度（简单/审批/整改）
5. 派单模式（手动/自动/抢单）
6. 移动端用户体系
7. 工单关联关系
8. 处理记录粒度
9. 角色权限划分
