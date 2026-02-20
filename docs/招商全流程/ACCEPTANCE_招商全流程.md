# ACCEPTANCE - 招商管理全流程验收报告

> 更新时间: 2026-02-15

## 任务完成总览

| 任务 | 描述 | 状态 | 交付物 |
|------|------|------|--------|
| T1 | 数据库SQL（菜单+建表+字段） | ✅ 完成 | 4个SQL文件 |
| T2 | 装修管理后端 | ✅ 完成 | 6个Java文件 |
| T3 | 品牌字段扩展后端 | ✅ 完成 | MerchantBrand实体更新 |
| T4 | 模拟落位后端 | ✅ 完成 | 9个Java文件(VO/DTO/Mapper/Service/Controller) |
| T5 | 招商进度状态增强后端 | ✅ 完成 | Mapper XML + ServiceImpl更新 |
| T6 | 工作台进度图层增强前端 | ✅ 完成 | merchantWorkbench.js配置更新 |
| T7 | 业态规划独立前端页面 | ✅ 完成 | orgRatio.js API + businessPlan/index.vue |
| T8 | 装修管理前端页面 | ✅ 完成 | renovation.js API + renovation/index.vue |
| T9 | 品牌管理页面增强 | ✅ 完成 | brand/index.vue大幅更新 |
| T10 | 模拟落位前端页面 | ✅ 完成 | placement.js API + placement/index.vue |
| T11 | 工作台面板跳转联动 | ✅ 完成 | workbench配置+路由+面板更新 |
| T12 | 合同附件管理 | ✅ 完成 | ContractTerms.vue重写 |
| T13 | 集成测试与验收 | ✅ 完成 | 本文档 |
| T14 | 招商意向页面重写 | ✅ 完成 | intention/index.vue完全重写 |
| T15 | 招商计划页面重写 | ✅ 完成 | plan/index.vue完全重写 |
| T16 | 招商任务页面重写 | ✅ 完成 | task/index.vue完全重写 |
| T17 | 商户管理页面补全 | ✅ 完成 | merchant/info/index.vue大幅更新 |
| T18 | 工作流审批集成(桩) | ✅ 完成 | 3个Java文件(Interface/Impl/Controller) |

**完成率: 18/18 = 100%**

---

## 后端交付物清单

### 新建文件

| 文件路径 | 说明 |
|----------|------|
| `backend/.../entity/MerchantRenovation.java` | 装修管理实体 |
| `backend/.../mapper/MerchantRenovationMapper.java` | 装修管理Mapper接口 |
| `backend/.../resources/mapper/MerchantRenovationMapper.xml` | 装修管理SQL映射 |
| `backend/.../service/IRenovationService.java` | 装修管理服务接口 |
| `backend/.../service/impl/RenovationServiceImpl.java` | 装修管理服务实现 |
| `backend/.../controller/RenovationController.java` | 装修管理控制器 |
| `backend/.../vo/PlacementOverviewVO.java` | 落位概览VO |
| `backend/.../vo/PlacementListVO.java` | 落位列表VO |
| `backend/.../dto/PlacementAssignDTO.java` | 分配落位DTO |
| `backend/.../dto/PlacementReplaceDTO.java` | 替换品牌DTO |
| `backend/.../mapper/PlacementMapper.java` | 落位Mapper接口 |
| `backend/.../resources/mapper/PlacementMapper.xml` | 落位SQL映射 |
| `backend/.../service/IPlacementService.java` | 落位服务接口 |
| `backend/.../service/impl/PlacementServiceImpl.java` | 落位服务实现 |
| `backend/.../controller/PlacementController.java` | 落位控制器 |
| `backend/.../service/IContractApprovalService.java` | 合同审批接口 |
| `backend/.../service/impl/ContractApprovalServiceImpl.java` | 合同审批桩实现 |
| `backend/.../controller/ContractApprovalController.java` | 合同审批控制器 |

### 修改文件

| 文件路径 | 修改内容 |
|----------|----------|
| `backend/.../resources/mapper/MerchantWorkbenchMapper.xml` | PROGRESS图层增加RENOVATING状态检测 |
| `backend/.../service/impl/MerchantWorkbenchServiceImpl.java` | 进度分布增至8种状态 |
| `backend/.../vo/AssetLayerVO.java` | 已有字段覆盖装修状态 |

### 编译验证
- `mvn compile` → **BUILD SUCCESS** (无编译错误)

---

## 前端交付物清单

### 新建文件

| 文件路径 | 说明 |
|----------|------|
| `frontend/src/api/merchant/orgRatio.js` | 项目级业态配比API |
| `frontend/src/api/merchant/placement.js` | 模拟落位API |
| `frontend/src/api/merchant/renovation.js` | 装修管理API |
| `frontend/src/views/merchant/businessPlan/index.vue` | 业态规划页面(L1+L2) |
| `frontend/src/views/merchant/placement/index.vue` | 模拟落位页面 |
| `frontend/src/views/operation/renovation/index.vue` | 装修管理页面 |

### 修改文件

| 文件路径 | 修改内容 |
|----------|----------|
| `frontend/src/config/merchantWorkbench.js` | 增加RENOVATING色值、右键菜单导航项、生命周期装修按钮 |
| `frontend/src/views/merchant/workbench/index.vue` | handleAction增加3个导航路由 |
| `frontend/src/views/merchant/workbench/components/MerchantPanel.vue` | 合同卡片增加"装修"按钮 |
| `frontend/src/views/merchant/brand/index.vue` | 增加brandType搜索、经营条件表单、合作案例字段 |
| `frontend/src/views/merchant/intention/index.vue` | 完全重写（修复模板错误） |
| `frontend/src/views/merchant/contract/index.vue` | defaultFormData增加attachments |
| `frontend/src/views/merchant/contract/components/ContractTerms.vue` | 增加附件上传管理 |

### 前端规范合规性

| 检查项 | 状态 |
|--------|------|
| Dialog内select/datepicker使用`:teleported="false"` | ✅ |
| 只使用Lucide Icons（不使用Element Plus Icons） | ✅ |
| ID prop类型使用`[String, Number]` | ✅ |
| 事件处理null安全（可选链） | ✅ |
| `v-hasPermi`权限指令配置 | ✅ |
| API错误处理完整 | ✅ |

---

## API接口清单（新增）

### 装修管理 `/api/operation/renovation`

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/page` | operation:renovation:list | 分页查询 |
| GET | `/{id}` | operation:renovation:list | 详情 |
| POST | `/` | operation:renovation:add | 创建申请 |
| PUT | `/` | operation:renovation:edit | 更新申请 |
| POST | `/{id}/permit` | operation:renovation:edit | 许可 |
| POST | `/{id}/start` | operation:renovation:edit | 进场施工 |
| POST | `/{id}/complete` | operation:renovation:edit | 标记完工 |
| POST | `/{id}/accept` | operation:renovation:edit | 验收 |
| DELETE | `/{id}` | operation:renovation:delete | 删除 |
| GET | `/statistics` | operation:renovation:list | 统计 |

### 模拟落位 `/api/merchant/placement`

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/overview` | merchant:placement:list | 概览统计 |
| GET | `/page` | merchant:placement:list | 分页列表 |
| POST | `/assign` | merchant:placement:add | 分配落位 |
| PUT | `/replace` | merchant:placement:edit | 替换品牌 |
| DELETE | `/clear/{shopId}` | merchant:placement:delete | 清空落位 |
| GET | `/candidate-brands/{shopId}` | merchant:placement:list | 候选品牌 |

### 合同审批 `/api/merchant/contract/approval`

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| POST | `/submit/{contractId}` | merchant:contract:status | 提交审批 |
| POST | `/approve/{contractId}` | merchant:contract:approve | 审批通过 |
| POST | `/reject/{contractId}` | merchant:contract:approve | 审批驳回 |

---

## 业务流程验证

### 招商进度管线（8状态）
```
待招商(VACANT) → 洽谈中(NEGOTIATING) → 意向中(ACTIVE) → 已签约(SIGNED)
    → 装修中(RENOVATING) → 已开业(ENTERED)
    辅助: 预留(RESERVED) | 维修中(MAINTENANCE)
```
- ✅ 后端Mapper正确JOIN装修表检测RENOVATING状态
- ✅ 前端配置新增RENOVATING色值(#F39C12)和标签

### 装修状态流转
```
APPLIED → PERMITTED → IN_PROGRESS → COMPLETED → ACCEPTED/REJECTED
```
- ✅ 后端Service强制顺序流转
- ✅ 前端时间线可视化各节点状态

### 合同审批流程
```
DRAFT → PENDING → ACTIVE (通过) / DRAFT (驳回)
```
- ✅ 桩实现直接变更状态
- ✅ TODO注释标记工作流引擎对接点
