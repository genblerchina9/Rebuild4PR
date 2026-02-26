# 意向金管理与正式落位功能 - 验收报告

## 任务概述

本次开发完成了招商模块的两个重要功能：
1. **意向金管理** - 支持多费用项配置和收款管理
2. **正式落位** - 基于意向确认和意向金的前置校验落位功能

## 完成情况

### 后端开发 (已完成 ✅)

#### 1. 数据库结构 (T1)
- **文件**: `backend/src/main/resources/sql/35_intention_deposit_tables.sql`
- 扩展 `merchant_intention` 表添加确认相关字段
- 创建 `intention_deposit_fee` 费用明细表
- 创建 `intention_deposit_record` 收款记录表
- 扩展 `merchant_placement` 表添加正式落位字段
- 添加菜单和权限配置

#### 2. 意向确认功能 (T2)
- **实体**: `MerchantIntention` 扩展确认字段
- **服务**: 意向确认状态流转逻辑
- **接口**: 确认单编号生成、提交确认、审核通过/拒绝

#### 3. 意向金管理 (T3)
- **实体**:
  - `IntentionDepositFee.java` - 费用配置
  - `IntentionDepositRecord.java` - 收款记录
- **服务**:
  - `IIntentionDepositFeeService` - 费用配置管理
  - `IIntentionDepositRecordService` - 收款记录管理
- **控制器**: `IntentionDepositController.java`
  - `GET /fee-item-list/{intentionId}` - 获取可配置费用项
  - `GET /fee-list/{intentionId}` - 获取已配置费用列表
  - `POST /fee-save/{intentionId}` - 保存费用配置
  - `GET /record/list/{intentionId}` - 获取收款记录
  - `POST /record/receive` - 录入收款
  - `PUT /record/{id}/deduct` - 发起抵扣
  - `PUT /record/{id}/refund-apply` - 申请退款

#### 4. 正式落位功能 (T4)
- **扩展**: `MerchantPlacement` 实体
- **控制器**: `PlacementController` 扩展接口
  - `GET /formal/candidates` - 获取可落位意向列表
  - `GET /formal/validate` - 校验意向是否可落位
  - `POST /formal/create` - 发起正式落位
  - `PUT /formal/{id}/effect` - 落位生效
  - `PUT /formal/{id}/cancel` - 取消落位

### 前端开发 (已完成 ✅)

#### 5. 洽谈与意向工作台 (T5)
- **页面**: `frontend/src/views/merchant/intention/index.vue`
- 统计卡片展示（待跟进/确认中/已收款/可落位）
- 详情抽屉包含4个Tab：基本信息、洽谈记录、意向确认、意向金

#### 6. 意向金管理组件 (T6)
- **组件**: `frontend/src/views/merchant/intention/components/IntentionDepositPanel.vue`
- 功能：
  - 费用配置表格（支持从fee_item选择多个费用项）
  - 收款记录列表
  - 录入收款弹窗
  - 抵扣/退款操作弹窗
  - 收款统计展示

#### 7. 正式落位页面 (T7)
- **页面**: `frontend/src/views/merchant/formalPlacement/index.vue`
- 功能：
  - 统计卡片（可落位意向、待生效、已生效、已取消）
  - 可落位意向列表Tab
  - 落位记录列表Tab
  - 发起落位弹窗（带校验错误提示）
  - 落位详情/生效/取消操作

### API封装 (已完成 ✅)

- **意向金**: `frontend/src/api/merchant/intentionDeposit.js`
- **正式落位**: `frontend/src/api/merchant/placement.js` 扩展

### 国际化 (已完成 ✅)

- **中文**: `frontend/src/locales/zh-CN/merchant.js` 添加 `deposit` 和 `formalPlacement` 命名空间
- **英文**: `frontend/src/locales/en-US/merchant.js` 对应翻译

## 验收标准

| 标准 | 状态 | 说明 |
|-----|------|-----|
| 数据库脚本可执行 | ✅ | `35_intention_deposit_tables.sql` |
| 后端编译通过 | ✅ | 无编译错误 |
| 前端构建通过 | ✅ | npm run build 成功 |
| 费用配置功能 | ✅ | 支持多费用项配置 |
| 收款录入功能 | ✅ | 支持多种付款方式 |
| 抵扣/退款功能 | ✅ | 弹窗表单完整 |
| 正式落位校验 | ✅ | 校验失败时显示错误提示 |
| 国际化支持 | ✅ | 中英文翻译完成 |

## 部署步骤

### 1. 执行数据库脚本
```bash
mysql -u root -p mall_management < backend/src/main/resources/sql/35_intention_deposit_tables.sql
```

### 2. 重启后端服务
```bash
# 使用项目重启脚本
powershell -ExecutionPolicy Bypass -File restart-service.ps1 -Service backend
```

### 3. 重启前端服务
```bash
cd frontend
npm run dev
```

## 待办事项

1. **费用项目配置**: 需要在 `fee_item` 表中配置 `category='INTENTION'` 的费用项
   ```sql
   INSERT INTO fee_item (fee_item_name, fee_item_code, category, status)
   VALUES ('意向金', 'INTENTION_FEE', 'INTENTION', 1);
   ```

2. **菜单配置**: 执行SQL脚本后，需要在角色管理中为相应角色分配"正式落位"菜单权限

3. **工作流集成**: 正式落位的审批工作流字段已预留（`workflow_instance_id`, `workflow_status`），待工作流系统完善后集成

## 文件清单

### 后端新增/修改
```
backend/src/main/resources/sql/
└── 35_intention_deposit_tables.sql          # 数据库脚本

backend/src/main/java/com/mallmanagesystem/
├── entity/
│   ├── IntentionDepositFee.java             # 费用配置实体
│   └── IntentionDepositRecord.java          # 收款记录实体
├── service/
│   ├── IIntentionDepositFeeService.java     # 费用服务接口
│   ├── IIntentionDepositRecordService.java  # 收款服务接口
│   └── impl/
│       ├── IntentionDepositFeeServiceImpl.java
│       └── IntentionDepositRecordServiceImpl.java
├── mapper/
│   ├── IntentionDepositFeeMapper.java
│   └── IntentionDepositRecordMapper.java
└── controller/
    └── IntentionDepositController.java      # 意向金管理接口
```

### 前端新增/修改
```
frontend/src/
├── api/merchant/
│   ├── intentionDeposit.js                  # 意向金API
│   └── placement.js                         # 扩展正式落位API
├── views/merchant/
│   ├── intention/
│   │   ├── index.vue                        # 意向管理页面（已集成意向金Tab）
│   │   └── components/
│   │       └── IntentionDepositPanel.vue    # 意向金管理组件
│   └── formalPlacement/
│       └── index.vue                        # 正式落位页面
└── locales/
    ├── zh-CN/merchant.js                    # 中文翻译
    └── en-US/merchant.js                    # 英文翻译
```

---

**验收日期**: 2026-02-23
**验收人**: team-lead
