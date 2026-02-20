# TASK - 招商管理全流程任务拆分（修订版）

> 修订说明：基于深度字段审计，新增T14-T17任务，修正已有页面的严重模板错误。

## 任务依赖图

```mermaid
graph TD
    T1[T1: 数据库SQL - 菜单+建表+字段] --> T2[T2: 装修管理后端]
    T1 --> T3[T3: 品牌字段扩展后端]
    T1 --> T4[T4: 模拟落位后端]
    T1 --> T5[T5: 招商进度状态增强后端]

    T2 --> T8[T8: 装修管理前端页面]
    T3 --> T9[T9: 品牌管理页面增强]
    T4 --> T10[T10: 模拟落位前端页面]
    T5 --> T6[T6: 工作台进度图层增强]

    T1 --> T7[T7: 业态规划独立前端页面]
    T1 --> T14[T14: 招商意向页面重写]
    T1 --> T15[T15: 招商计划页面重写]
    T1 --> T16[T16: 招商任务页面重写]
    T1 --> T17[T17: 商户管理页面补全]

    T6 --> T11[T11: 工作台面板跳转联动]
    T8 --> T11
    T10 --> T11

    T1 --> T12[T12: 合同附件管理]

    T11 --> T13[T13: 集成测试与验收]
    T7 --> T13
    T9 --> T13
    T12 --> T13
    T14 --> T13
    T15 --> T13
    T16 --> T13
    T17 --> T13
```

---

## 问题汇总（审计发现）

### 严重问题：3个页面为错误模板复制品

| 页面 | 问题 | 影响 |
|------|------|------|
| intention/index.vue | 表单字段是品牌管理的复制品（intentionName/intentionCode/contactPerson/foundingYear等），与MerchantIntention实体完全不匹配 | **页面不可用** |
| plan/index.vue | 表单字段是品牌管理的复制品（planName/planCode/planLevel/contactPerson等），与MerchantPlan实体完全不匹配 | **页面不可用** |
| task/index.vue | 表单字段是品牌管理的复制品（taskName/taskCode/taskLevel/contactPerson等），与MerchantTask实体完全不匹配 | **页面不可用** |

### 重要问题：商户管理页面字段大量缺失

MerchantInfo实体有32个业务字段，前端表单只展示15个基础字段，缺失17个已有后端字段的录入界面。

### 一般问题：品牌管理缺少部分字段

cooperationCases、brandLogo 后端有但前端未展示；面积需求、工程条件等PRD要求但后端也缺少。

### 确认：现场管理完全空白

仅有空壳页面，无任何后端实现。本次纳入营运管理模块统一规划。

---

## T1: 数据库SQL（菜单注册 + 建表 + 字段扩展）

**优先级**: P0 | **复杂度**: 低 | **依赖**: 无

### 输出交付物
- `23_merchant_menu_extend.sql` - 菜单注册（含现场管理改造）
- `24_merchant_renovation.sql` - 装修管理建表
- `25_merchant_brand_extend.sql` - 品牌字段扩展
- `26_contract_attachments.sql` - 合同附件字段

### 实现要点
1. 招商管理(1200)下新增7个C类菜单：招商工作台(1210)、业态规划(1211)、模拟落位(1212)、招商洽谈(1213)、招商意向(1214)、招商计划(1215)、招商任务(1216)
2. 营运管理(1400)下：新增装修管理(1410)菜单；现有现场管理(1401)保留菜单但暂不实现功能
3. 每个C类菜单配套F类按钮权限（list/add/edit/delete）
4. merchant_renovation 建表
5. merchant_brand 增加字段：min_area, max_area, need_exhaust, need_power, power_demand, rent_tolerance, brand_type(主力店/次主力/散铺)
6. merchant_contract 增加 attachments 字段

### 验收标准
- SQL可重复执行（INSERT IGNORE 或 IF NOT EXISTS）
- 菜单层级和排序正确
- 权限标识命名规范统一

---

## T2: 装修管理后端

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

### 输出交付物
- MerchantRenovation.java（实体）
- MerchantRenovationMapper.java + XML
- IRenovationService.java + RenovationServiceImpl.java
- RenovationController.java
- RenovationStatisticsVO.java

### 实现要点
1. 实体类字段与数据库对齐，使用Lombok
2. Service层：
   - 创建装修申请（校验关联合同存在且生效）
   - 审批许可 → PERMITTED
   - 确认进场 → IN_PROGRESS
   - 标记完工 → COMPLETED
   - 竣工验收 → ACCEPTED / REJECTED
   - 分页列表查询（状态+楼层+品牌筛选）
   - 统计各状态数量
3. Controller RESTful接口 + 权限注解 `@PreAuthorize`
4. 状态只能按顺序推进（不可跳跃/回退，REJECTED除外）

### 验收标准
- 编译通过
- 状态流转严格符合设计

---

## T3: 品牌字段扩展后端

**优先级**: P1 | **复杂度**: 低 | **依赖**: T1

### 输出交付物
- 更新 MerchantBrand.java 增加新字段

### 实现要点
1. 实体增加：minArea, maxArea, needExhaust, needPower, powerDemand, rentTolerance, brandType
2. MyBatis-Plus自动处理CRUD，无需修改Service/Controller

### 验收标准
- 编译通过，CRUD接口正确返回新字段

---

## T4: 模拟落位后端

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

### 输出交付物
- PlacementController.java
- IPlacementService.java + PlacementServiceImpl.java
- PlacementOverviewVO.java
- PlacementListVO.java
- PlacementMapper.xml（联查SQL）

### 实现要点
1. 概览统计：asset_shop LEFT JOIN merchant_intention(ACTIVE)，按intention有无统计落位率，按业态分组
2. 列表查询：asset_shop LEFT JOIN merchant_intention LEFT JOIN merchant_brand，支持多条件筛选
3. 落位分配：调用 MerchantIntentionService 创建意向，来源标识"模拟落位"
4. 替换品牌：取消原意向 + 创建新意向
5. 清空落位：取消意向
6. 候选品牌：按铺位业态+面积匹配排序

### 验收标准
- 编译通过，概览统计/列表/落位操作均正确

---

## T5: 招商进度状态增强后端

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

### 输出交付物
- 更新 MerchantWorkbenchServiceImpl 进度计算逻辑
- 更新 AssetLayerVO 支持 RENOVATING

### 实现要点
1. 进度状态计算优先级：
   ```
   ENTERED（已开业）→ RENOVATING（装修中）→ SIGNED（已签约）→ ACTIVE（意向中）→ NEGOTIATING（洽谈中）→ RESERVED → MAINTENANCE → VACANT
   ```
2. 关联查询 merchant_renovation 表判断装修状态
3. 统计数据包含新状态

### 验收标准
- 工作台进度图层所有状态可正确触发

---

## T6: 工作台进度图层增强（前端）

**优先级**: P0 | **复杂度**: 低 | **依赖**: T5

### 输出交付物
- 更新 merchantWorkbench.js 配置

### 实现要点
1. PROGRESS colors 增加 RENOVATING: { color: '#F39C12', label: '装修中' }
2. ENTERED label 从"已入驻"改为"已开业"
3. 图例面板自动适配

### 验收标准
- 进度图层显示8种状态色块，图例正确

---

## T7: 业态规划独立前端页面

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

### 输出交付物
- `frontend/src/views/merchant/businessPlan/index.vue`
- `frontend/src/api/merchant/businessPlan.js`（如需）

### 实现要点
1. el-tabs 切换：项目业态规划(L1组织级) / 楼层业态分配(L2楼层级)
2. L1 Tab：一级业态比例配置表格（可编辑）+ 饼图/比例条可视化 + 总和=100%校验 + 批量保存
3. L2 Tab：楼层选择 + 二级业态比例表格 + 参考已有 BusinessPlanningPanel
4. 统计卡片：总面积、已规划面积、覆盖率

### 验收标准
- L1/L2两级可正常配置和保存
- 比例校验生效

---

## T8: 装修管理前端页面

**优先级**: P0 | **复杂度**: 中 | **依赖**: T2

### 输出交付物
- `frontend/src/views/operation/renovation/index.vue`
- `frontend/src/api/merchant/renovation.js`

### 实现要点
1. 统计卡片（待审核/装修中/待验收/已完成）
2. 筛选栏 + 表格列表 + 分页
3. 操作按钮按状态条件显示
4. 新建申请弹窗（选合同→自动带出铺位/品牌/商户）
5. 详情弹窗（el-timeline展示流程节点）
6. 验收弹窗（通过/不通过 + 备注）

### 验收标准
- 全流程：申请→许可→进场→完工→验收
- Dialog内组件加 `:teleported="false"`

---

## T9: 品牌管理页面增强

**优先级**: P1 | **复杂度**: 低 | **依赖**: T3

### 输出交付物
- 更新 brand/index.vue

### 实现要点
1. 表单增加字段区域"经营条件"：
   - 品牌类型（主力店/次主力/散铺）下拉选择
   - 面积需求（最小/最大）数字输入
   - 工程条件（需排烟、需独立电表）开关
   - 电量需求 文本输入
   - 租金承受力 数字输入
2. 表单增加已有但未展示的字段：cooperationCases（合作案例）
3. 表格可选列展示新字段
4. 列表筛选增加品牌类型

### 验收标准
- 新字段可正常录入和显示

---

## T10: 模拟落位前端页面

**优先级**: P0 | **复杂度**: 中偏高 | **依赖**: T4

### 输出交付物
- `frontend/src/views/merchant/placement/index.vue`
- `frontend/src/api/merchant/placement.js`

### 实现要点
1. 统计卡片：铺位总数/已落位/落位率/按业态落位率
2. 筛选栏：楼层、业态、落位状态、品牌等级
3. 主表格：铺位编号、楼层、面积、规划业态、落位品牌（Tag样式区分）、品牌等级、意向状态、操作列
4. 落位弹窗：铺位信息只读 + 品牌选择（搜索+面积匹配度提示）+ 基础租金条件
5. "在工作台中查看"跳转按钮
6. 标题和操作均使用"模拟落位"术语

### 验收标准
- 统计数据正确，落位/替换/清空操作正确
- 页面术语为"模拟落位"

---

## T11: 工作台面板跳转联动

**优先级**: P1 | **复杂度**: 低 | **依赖**: T6, T8, T10

### 输出交付物
- 更新 MerchantPanel.vue

### 实现要点
1. 右侧面板增加"相关页面"区域（el-link跳转）
2. 根据铺位状态动态显示：查看业态规划、查看落位方案、洽谈记录、意向详情、合同详情、装修进度
3. 各独立页面检测 query.shopId 参数自动筛选

### 验收标准
- 跳转链接正确，目标页面能定位到对应铺位

---

## T12: 合同附件管理

**优先级**: P1 | **复杂度**: 低 | **依赖**: T1

### 输出交付物
- 更新 MerchantContract.java 增加 attachments 字段
- 更新合同页面增加附件区域
- 文件上传接口（如需新增）

### 实现要点
1. 后端实体增加 attachments（String, JSON存储）
2. 前端合同表单增加附件上传（el-upload）
3. 附件列表展示 + 下载 + 删除

### 验收标准
- 合同可上传/下载/删除附件

---

## T13: 集成测试与验收

**优先级**: P0 | **复杂度**: 中 | **依赖**: 所有其他任务

### 验收清单
1. [ ] 菜单结构：所有新增菜单正确显示，排序符合业务流程
2. [ ] 业态规划页面：L1/L2两级配置可操作
3. [ ] 模拟落位页面：落位/替换/清空全流程
4. [ ] 装修管理页面：申请→许可→进场→完工→验收全流程
5. [ ] 品牌管理：新字段（品牌类型/面积/工程条件）可录入显示
6. [ ] 合同管理：附件上传下载
7. [ ] 工作台进度图层：8种状态正确着色
8. [ ] 工作台面板跳转：各链接正确跳转
9. [ ] **招商意向页面**：表单字段与实体对齐，CRUD正确
10. [ ] **招商计划页面**：表单字段与实体对齐，CRUD正确
11. [ ] **招商任务页面**：表单字段与实体对齐，CRUD正确
12. [ ] **商户管理页面**：所有业务字段可录入显示
13. [ ] 权限控制：各菜单和操作权限生效
14. [ ] 编译通过：前后端编译无错误
15. [ ] 全流程串联：业态规划→模拟落位→洽谈→意向→签约→装修→开业

---

## T14: 招商意向独立页面重写 ★ 新增

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

> **问题背景**: 当前 intention/index.vue 是品牌管理页面的错误复制品，表单字段（intentionName/intentionCode/contactPerson/foundingYear等）与 MerchantIntention 实体完全不匹配，页面不可用。

### 输出交付物
- 重写 `frontend/src/views/merchant/intention/index.vue`

### 实现要点

**搜索筛选区**：
- 关键字搜索（意向编号/品牌名/商户名）
- 意向状态筛选（ACTIVE/EXPIRED/CANCELLED/CONVERTED）
- 楼层筛选
- 日期范围筛选

**表格列**：
- intentionNo（意向编号）
- merchantName（商户名称）- 关联显示
- brandName（品牌名称）- 关联显示
- assetName/shopCode（铺位信息）- 关联显示
- proposedRent（建议租金）
- proposedArea（建议面积）
- proposedStartDate / proposedEndDate（租期）
- rentFreePeriod（免租期）
- intentionStatus（意向状态）- Tag样式
- intentionDate（创建日期）
- expiryDate（到期日期）
- 操作列：编辑、详情、取消、转化签约

**新增/编辑表单（el-dialog）**：
- 商户选择（el-select远程搜索）- 必填
- 品牌选择（el-select）- 必填
- 铺位选择（el-select，显示楼层+编号+面积）- 必填
- 签约公司（text）
- 意向日期（date-picker）
- 到期日期（date-picker）
- 建议租金（number）- 必填
- 建议面积（number）
- 租金计算方式（select: 固定/扣点/保底取高）
- 扣点比例（conditional，number 0-100）
- 保底金额（conditional，number）
- 物业管理费（number）
- 年递增率（number 0-100）
- 免租期（number 月）
- 保证金（number）
- 缴费方式（select: 月付/季付/年付）
- 经营方案（textarea）
- 特殊要求（textarea）
- 备注（textarea）

**详情弹窗（只读展示）**：
- 全部字段分组展示（基本信息、租金条件、保证金、附加条件）

### 验收标准
- 表单字段与 MerchantIntention 实体完全对齐
- CRUD操作正确（通过已有API `/api/merchant/intention/*`）
- 意向状态Tag颜色区分
- Dialog内 select/date-picker 加 `:teleported="false"`

---

## T15: 招商计划独立页面重写 ★ 新增

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

> **问题背景**: 当前 plan/index.vue 是品牌管理的错误复制品，字段完全不匹配 MerchantPlan 实体。

### 输出交付物
- 重写 `frontend/src/views/merchant/plan/index.vue`

### 实现要点

**搜索筛选区**：
- 关键字搜索（计划名称）
- 计划类型（ANNUAL/QUARTERLY/MONTHLY）
- 审批状态（DRAFT/PENDING/APPROVED/REJECTED）

**表格列**：
- planName（计划名称）
- planType（类型: 年度/季度/月度）
- targetStartDate / targetEndDate（目标周期）
- targetRentRate（目标出租率 %）
- targetTotalIncome（目标收入）
- responsiblePerson（负责人）
- approvalStatus（审批状态）- Tag样式
- createTime

**新增/编辑表单**：
- 计划名称（text）- 必填
- 计划类型（select: 年度/季度/月度）- 必填
- 目标开始日期 / 结束日期（date-picker）- 必填
- 目标出租率（number 0-100）
- 目标总收入（number）
- 业态目标（textarea，JSON格式或可视化编辑）
- 关键任务描述（textarea）
- 计划描述（textarea）
- 负责人（text）
- 参与人（text）
- 备注（textarea）

### 验收标准
- 字段与 MerchantPlan 实体完全对齐
- CRUD正确
- 审批状态Tag样式区分

---

## T16: 招商任务独立页面重写 ★ 新增

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1

> **问题背景**: 当前 task/index.vue 是品牌管理的错误复制品，字段完全不匹配 MerchantTask 实体。

### 输出交付物
- 重写 `frontend/src/views/merchant/task/index.vue`

### 实现要点

**搜索筛选区**：
- 关键字搜索（任务名称）
- 任务类型（RECRUITMENT/NEGOTIATION/SIGNING/OTHER）
- 任务状态（PENDING/IN_PROGRESS/COMPLETED/CANCELLED/OVERDUE）
- 负责人筛选

**表格列**：
- taskName（任务名称）
- taskType（类型: 招商/洽谈/签约/其他）
- planName（关联计划）- 关联显示
- assignedTo（负责人）
- deadline（截止日期）
- taskStatus（任务状态）- Tag样式 + 进度条
- progress（完成进度 %）
- createTime

**新增/编辑表单**：
- 关联计划（select，远程获取计划列表）
- 任务名称（text）- 必填
- 任务类型（select）- 必填
- 目标资产类型（select）
- 目标铺位（select）
- 目标商户（select）
- 目标商户数量（number）
- 目标收入（number）
- 截止日期（date-picker）- 必填
- 负责人（text）- 必填
- 任务描述（textarea）
- 任务要求（textarea）
- 备注（textarea）

**任务状态更新功能**：
- 列表操作列：开始执行、完成、取消
- 完成时填写 actualResults 和 completionDate

### 验收标准
- 字段与 MerchantTask 实体完全对齐
- CRUD正确
- 状态Tag + 进度条正确显示

---

## T17: 商户管理页面补全 ★ 新增

**优先级**: P0 | **复杂度**: 中 | **依赖**: 无

> **问题背景**: MerchantInfo实体有32个业务字段，前端只展示15个基础字段，17个已有后端字段缺少录入界面。

### 输出交付物
- 更新 `frontend/src/views/merchant/info/index.vue`

### 实现要点

**表单分组改造（使用el-tabs或折叠面板）**：

Tab1 - 基本信息（已有，保留）：
- merchantName, merchantCode, merchantLevel, industryId
- contactPerson, contactPhone, contactEmail
- website, remark

Tab2 - 企业信息（新增录入区）：
- merchantType（商户类型: 公司/个人/加盟）- select
- legalPerson（法人代表）
- businessLicense（营业执照号）
- registeredCapital（注册资本）
- establishedDate（成立日期）- date-picker
- businessScope（经营范围）- textarea
- registeredAddress（注册地址）
- officeAddress（办公地址）

Tab3 - 财务信息（新增录入区）：
- bankName（开户银行）
- bankAccount（银行账号）
- accountName（户名）
- taxNumber（税号）

Tab4 - 业务信息（新增录入区）：
- brandId（关联品牌）- select
- merchantStatus（商户状态: 潜在/意向/签约）- select
- creditRating（信用评级）
- cooperationHistory（合作历史）- textarea

**表格列增强**：
- 增加merchantType、merchantStatus列
- merchantStatus 使用Tag样式

**筛选增强**：
- 增加商户类型、商户状态筛选

### 验收标准
- 所有32个业务字段都可录入和显示
- 表单分组清晰
- Dialog内select/date-picker加 `:teleported="false"`

---

## T18: 招商全流程审批接入预留 ★ 新增

**优先级**: P0 | **复杂度**: 中 | **依赖**: T1, T2（装修后端需先完成）

> **需求背景**: 招商全流程关键操作节点需预留审批能力，接入现有工作流底座。通过配置控制是否启用审批——不配置审批流程时直接执行，配置后自动走审批。

### 输出交付物

**后端（4个回调类 + 1个SQL）**：
- `BusinessPlanApproveCallback.java` - 业态规划审批回调
- `ContractApproveCallback.java` - 合同审批回调
- `RenovationPermitCallback.java` - 装修许可审批回调
- `RenovationAcceptCallback.java` - 竣工验收审批回调
- `27_workflow_business_types.sql` - 业务类型注册 + 实体审批字段

**前端（修改已有页面）**：
- 业态规划页面：增加"提交审批"按钮，使用 `submitWithWorkflow()`
- 合同管理页面：增加"提交审批"按钮，使用 `submitWithWorkflow()`
- 装修管理页面："审核许可"和"竣工验收"接入 `submitWithWorkflow()`
- 各页面：增加审批状态Tag展示 + 审批中记录禁止编辑

### 实现要点

#### 后端

1. **4个回调类**均实现 `WorkflowBusinessCallback` 接口：
   - `getBusinessType()` 返回对应类型
   - `onApproved()` 执行业务状态变更
   - `onRejected()` 回退或保持状态
   - `getBusinessTitle()` 返回审批标题
   - `getBusinessUrl()` 返回业务页面路径
   - 使用 `@Component` 注册，`BusinessCallbackHandler` 自动发现

2. **业务类型注册SQL**：
   ```sql
   -- wf_business_process 表插入4条记录
   -- process_definition_id 为空（不绑定流程，仅声明类型）
   -- 管理员后续在工作流设计器中创建流程并绑定
   ```

3. **实体审批字段**：
   - `merchant_contract` 增加 `approval_status` + `approval_instance_id`
   - `org_business_ratio` 增加 `approval_status`
   - `floor_business_ratio` 增加 `approval_status`
   - 装修管理的status字段本身已含审批语义，无需额外字段

#### 前端

4. **统一接入模式**（所有页面相同）：
   ```javascript
   import { submitWithWorkflow } from '@/utils/workflowIntegration'

   async function handleSubmitApproval(record) {
     const result = await submitWithWorkflow({
       businessType: 'CONTRACT_APPROVE',
       businessId: record.id,
       businessTitle: `合同审批 - ${record.contractNo}`,
       businessUrl: '/merchant/contract',
       directAction: async () => { /* 无审批时直接执行 */ }
     })
     if (result.needApproval) {
       ElMessage.success('已提交审批')
     } else {
       ElMessage.success('操作成功')
     }
   }
   ```

5. **审批状态展示**：
   - 列表增加审批状态列（Tag样式：审批中/已通过/已驳回）
   - 审批中记录：编辑/删除按钮禁用，提示"审批进行中"
   - 审批驳回记录：显示驳回原因，允许修改后重新提交

6. **配置使用流程（管理员操作）**：
   ```
   工作流设计器 → 新建流程 → 设置审批节点 → 发布
   → 业务流程配置 → 绑定业务类型 → 完成
   → 对应页面操作自动走审批
   ```

### 验收标准
- 4个回调类注册成功（Spring启动无报错）
- 不配置流程时：所有操作正常直接执行（零影响）
- 配置流程后：操作自动走审批流程
- 审批通过后：业务状态正确变更
- 审批驳回后：业务状态正确回退
- 各页面审批状态Tag正确显示
- 审批中记录编辑/删除被禁用

---

## 任务执行顺序（修订v2）

```
第一批:            T1（数据库SQL）, T17（商户管理补全，无依赖）
第二批（并行）:    T2, T3, T4, T5, T7, T14, T15, T16
第三批（并行）:    T6, T8, T9, T10, T12, T18
第四批:            T11
第五批:            T13
```

## 任务总览

| 编号 | 任务 | 优先级 | 复杂度 | 类型 |
|------|------|--------|--------|------|
| T1 | 数据库SQL（菜单+建表+字段） | P0 | 低 | 基础设施 |
| T2 | 装修管理后端 | P0 | 中 | 新增模块 |
| T3 | 品牌字段扩展后端 | P1 | 低 | 增强 |
| T4 | 模拟落位后端 | P0 | 中 | 新增模块 |
| T5 | 招商进度状态增强后端 | P0 | 中 | 增强 |
| T6 | 工作台进度图层增强前端 | P0 | 低 | 增强 |
| T7 | 业态规划独立前端页面 | P0 | 中 | 新增页面 |
| T8 | 装修管理前端页面 | P0 | 中 | 新增页面 |
| T9 | 品牌管理页面增强 | P1 | 低 | 增强 |
| T10 | 模拟落位前端页面 | P0 | 中偏高 | 新增页面 |
| T11 | 工作台面板跳转联动 | P1 | 低 | 增强 |
| T12 | 合同附件管理 | P1 | 低 | 增强 |
| T13 | 集成测试与验收 | P0 | 中 | 验收 |
| **T14** | **招商意向页面重写** | **P0** | **中** | **修复重写** |
| **T15** | **招商计划页面重写** | **P0** | **中** | **修复重写** |
| **T16** | **招商任务页面重写** | **P0** | **中** | **修复重写** |
| **T17** | **商户管理页面补全** | **P0** | **中** | **增强** |
| **T18** | **招商全流程审批接入预留** | **P0** | **中** | **审批集成** |

**总计 18 个原子任务**

### 任务依赖图（最终版）

```mermaid
graph TD
    T1[T1: 数据库SQL] --> T2[T2: 装修管理后端]
    T1 --> T3[T3: 品牌字段扩展后端]
    T1 --> T4[T4: 模拟落位后端]
    T1 --> T5[T5: 招商进度状态增强后端]
    T1 --> T7[T7: 业态规划前端]
    T1 --> T14[T14: 招商意向重写]
    T1 --> T15[T15: 招商计划重写]
    T1 --> T16[T16: 招商任务重写]

    T17[T17: 商户管理补全]

    T2 --> T8[T8: 装修管理前端]
    T2 --> T18[T18: 审批接入预留]
    T3 --> T9[T9: 品牌管理增强]
    T4 --> T10[T10: 模拟落位前端]
    T5 --> T6[T6: 工作台进度图层]
    T1 --> T12[T12: 合同附件管理]

    T6 --> T11[T11: 工作台跳转联动]
    T8 --> T11
    T10 --> T11

    T11 --> T13[T13: 集成测试与验收]
    T7 --> T13
    T9 --> T13
    T12 --> T13
    T14 --> T13
    T15 --> T13
    T16 --> T13
    T17 --> T13
    T18 --> T13

    style T14 fill:#F56C6C,color:white
    style T15 fill:#F56C6C,color:white
    style T16 fill:#F56C6C,color:white
    style T17 fill:#E6A23C,color:white
    style T18 fill:#409EFF,color:white
```
