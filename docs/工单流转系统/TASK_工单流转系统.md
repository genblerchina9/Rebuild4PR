# 工单流转系统 - 任务拆分文档

> 创建时间: 2026-03-03
> 状态: 原子化阶段

## 任务依赖图

```mermaid
graph TD
    T1[T1: 数据库设计与初始化脚本] --> T2[T2: Entity + Mapper层]
    T2 --> T3[T3: 工单核心Service层]
    T2 --> T4[T4: 派单Service层]
    T2 --> T5[T5: 处理记录Service层]
    T3 --> T6[T6: 工作流回调集成]
    T3 --> T7[T7: 通知模板注册]
    T3 --> T8[T8: 后台Controller层]
    T4 --> T8
    T5 --> T8
    T6 --> T8
    T7 --> T8
    T8 --> T9[T9: 移动端+匿名API]
    T8 --> T10[T10: 安全配置+菜单权限]
    T10 --> T11[T11: 前端API封装+i18n]
    T11 --> T12[T12: 前端工单列表页]
    T11 --> T13[T13: 前端工单详情+时间线]
    T12 --> T14[T14: 前端弹窗组件]
    T13 --> T14
    T14 --> T15[T15: 前后端联调测试]
```

---

## T1: 数据库设计与初始化脚本

### 输入契约
- DESIGN 文档中的表结构定义
- 现有数据库连接配置

### 输出契约
- `backend/sql/54_work_order_init.sql` 初始化脚本
- 包含: 3张表(wo_work_order, wo_repair_detail, wo_order_log) + 菜单+权限数据

### 实现约束
- 表名前缀 `wo_`
- 字段命名 snake_case
- 必须包含逻辑删除字段 deleted
- 必须包含 create_time, update_time 公共字段
- 菜单挂载在"物业管理"目录下
- 权限编码: wo:list, wo:query, wo:add, wo:edit, wo:delete, wo:assign, wo:process, wo:verify, wo:close, wo:urge, wo:approve

### 验收标准
- [ ] SQL脚本可在现有数据库上正常执行
- [ ] 表结构与DESIGN文档一致
- [ ] 索引设置合理
- [ ] 菜单和权限数据正确插入

---

## T2: Entity + Mapper 层

### 输入契约
- T1 完成的数据库表结构
- 现有 Entity 编码规范(参考 MerchantRenovation)

### 输出契约
- `entity/WorkOrder.java` - 工单主实体
- `entity/RepairDetail.java` - 报修扩展实体
- `entity/OrderLog.java` - 处理记录实体
- `mapper/WorkOrderMapper.java` + XML - 工单 Mapper
- `mapper/RepairDetailMapper.java` + XML - 报修 Mapper
- `mapper/OrderLogMapper.java` + XML - 日志 Mapper
- `vo/WorkOrderVO.java` - 列表/详情VO
- `vo/WorkOrderStatisticsVO.java` - 统计VO
- `dto/WorkOrderCreateDTO.java` - 创建DTO
- `dto/WorkOrderAssignDTO.java` - 派单DTO
- `dto/WorkOrderProcessDTO.java` - 处理DTO
- `dto/WorkOrderVerifyDTO.java` - 验收DTO

### 实现约束
- Java 8 兼容
- Lombok: @Data, @TableName, @TableField
- IdType.ASSIGN_ID (雪花ID)
- @TableLogic 逻辑删除
- WorkOrderMapper.xml 需包含带 LEFT JOIN 的分页查询和详情查询
- VO 中包含关联名称字段(merchantName, shopName, buildingName 等)

### 验收标准
- [ ] Entity 字段与数据库表一一对应
- [ ] Mapper XML 的分页查询包含关联表 LEFT JOIN
- [ ] VO/DTO 定义完整，字段覆盖所有业务场景
- [ ] 编译通过

---

## T3: 工单核心 Service 层

### 输入契约
- T2 的 Entity/Mapper/DTO/VO
- 现有 Service 编码规范(参考 RenovationServiceImpl)

### 输出契约
- `service/IWorkOrderService.java` - 服务接口
- `service/impl/WorkOrderServiceImpl.java` - 服务实现

### 关键方法

| 方法 | 说明 | 状态转换 |
|------|------|---------|
| createOrder(dto) | 创建工单，生成编号 | → PENDING |
| updateOrder(id, dto) | 编辑(仅PENDING) | - |
| deleteOrder(id) | 删除(仅PENDING) | - |
| assignOrder(id, assignDTO) | 手动派单 | PENDING→ASSIGNED |
| putToPool(id) | 放入抢单池 | PENDING→POOL |
| acceptOrder(id) | 接单 | ASSIGNED→PROCESSING |
| addProcessLog(id, processDTO) | 添加处理记录 | - |
| completeOrder(id, processDTO) | 完成处理 | PROCESSING→COMPLETED |
| verifyOrder(id, verifyDTO) | 验收 | COMPLETED→VERIFIED/PROCESSING |
| closeOrder(id) | 关闭归档 | VERIFIED→CLOSED |
| transferOrder(id, assignDTO) | 转单 | PROCESSING→ASSIGNED |
| suspendOrder(id, remark) | 挂起 | PROCESSING→SUSPENDED |
| resumeOrder(id) | 恢复 | SUSPENDED→PROCESSING |
| urgeOrder(id) | 催办 | - (仅通知) |
| claimOrder(id) | 认领(抢单) | POOL→ASSIGNED |
| submitForApproval(id) | 提交审批 | PENDING→PENDING_APPROVAL |
| getPage(...) | 分页查询 | - |
| getDetail(id) | 详情(含日志) | - |
| getStatistics() | 统计数据 | - |
| generateOrderNo() | 生成工单编号 | - |

### 实现约束
- 严格的状态机校验: 每个操作前检查当前状态是否允许转换
- @Transactional 事务控制
- 每次状态变更都记录 OrderLog
- 调用 NotificationHelper 发送通知
- 工单编号格式: WO + yyyyMMdd + 4位序号

### 验收标准
- [ ] 所有状态转换方法正确实现状态机校验
- [ ] 每个写操作都记录 OrderLog
- [ ] 创建工单自动生成唯一编号
- [ ] 分页查询支持多条件筛选
- [ ] 编译通过

---

## T4: 派单 Service 层

### 输入契约
- T2 的 Entity/Mapper
- 用户/角色/部门的现有 Mapper

### 输出契约
- `service/IDispatchService.java` - 派单服务接口
- `service/impl/DispatchServiceImpl.java` - 派单服务实现

### 关键方法

| 方法 | 说明 |
|------|------|
| autoAssign(orderId) | 自动派单(轮询算法) |
| getAvailableHandlers(deptId) | 获取可派单人员列表 |

### 实现约束
- 自动派单算法: 负载最小优先(当前处理中工单数最少)
- 无可用人时降级为抢单池
- Java 8 兼容(不使用 List.of 等)

### 验收标准
- [ ] 自动派单选择负载最小的处理人
- [ ] 无可用人员时正确降级为 POOL
- [ ] getAvailableHandlers 返回正确的人员列表
- [ ] 编译通过

---

## T5: 处理记录 Service 层

### 输入契约
- T2 的 OrderLog Entity/Mapper

### 输出契约
- `service/IOrderLogService.java` - 日志服务接口
- `service/impl/OrderLogServiceImpl.java` - 日志服务实现

### 关键方法

| 方法 | 说明 |
|------|------|
| addLog(orderId, action, oldStatus, newStatus, remark, images) | 记录操作日志 |
| getLogsByOrderId(orderId) | 查询工单的所有日志(按时间排序) |

### 实现约束
- 自动获取当前用户信息(SecurityContextHolder)
- 日志只追加不修改

### 验收标准
- [ ] 日志记录包含完整的操作信息
- [ ] 查询结果按创建时间升序排列
- [ ] 编译通过

---

## T6: 工作流回调集成

### 输入契约
- T3 的 WorkOrderService
- 现有 WorkflowBusinessCallback 接口
- 现有 BusinessCallbackHandler 注册机制

### 输出契约
- `workflow/handler/WorkOrderWorkflowCallback.java` - 工单审批回调

### 关键方法

| 方法 | 说明 |
|------|------|
| getBusinessType() | 返回 "WORK_ORDER" |
| onProcessStart(id, instanceId) | 设置审批状态为 PENDING |
| onApproved(id, comment, vars) | 审批通过→自动派单 |
| onRejected(id, comment, vars) | 审批驳回→回退PENDING |
| onProcessWithdraw(id, comment) | 撤回→回退PENDING |

### 实现约束
- 审批通过后自动调用 DispatchService.autoAssign()
- 参考 ContractWorkflowCallback 实现模式

### 验收标准
- [ ] 回调正确注册到 BusinessCallbackHandler
- [ ] 审批通过触发自动派单
- [ ] 审批驳回正确回退状态
- [ ] 编译通过

---

## T7: 通知模板注册

### 输入契约
- DESIGN 文档中的通知模板定义
- 现有 NotificationTemplateRegistry

### 输出契约
- 在 `NotificationTemplateRegistry.init()` 中新增 9 个工单通知模板
- 新增角色 `property_supervisor`(物业主管) - SQL脚本

### 实现约束
- 模板 Key 前缀: WORK_ORDER_
- bizType: WORK_ORDER
- Java 8 兼容: 使用 Arrays.asList() 而非 List.of()

### 验收标准
- [ ] 所有 9 个模板正确注册
- [ ] 模板占位符定义正确
- [ ] 角色 Key 在 sys_role 表中存在
- [ ] 编译通过

---

## T8: 后台 Controller 层

### 输入契约
- T3/T4/T5 的 Service 层
- T6/T7 的集成层

### 输出契约
- `controller/WorkOrderController.java` - 后台工单 API

### 实现约束
- 路径前缀: `/api/wo`
- 所有写操作加 @Log 注解 (module="工单管理")
- 所有接口加 @PreAuthorize 权限控制
- 统一 Result<T> 响应格式
- 异常处理: try-catch + log.error + Result.error

### 验收标准
- [ ] API 路径规范，符合 RESTful 风格
- [ ] 权限控制完整
- [ ] @Log 注解覆盖所有写操作
- [ ] 编译通过

---

## T9: 移动端 + 匿名 API

### 输入契约
- T3 的 WorkOrderService
- T8 完成后的后台 API 验证

### 输出契约
- `controller/MobileWorkOrderController.java` - 移动端 API
- `controller/PublicWorkOrderController.java` - 匿名 API

### 实现约束
- MobileWorkOrderController: 需要登录认证，精简接口
- PublicWorkOrderController: 无需登录
  - 提交: 生成6位随机查询码
  - 查询: 通过查询码查状态，返回脱敏信息
  - 频率限制: 简单校验(同一手机号每小时最多5单)

### 验收标准
- [ ] 移动端 API 可正常响应
- [ ] 匿名提交生成查询码
- [ ] 匿名查询返回脱敏信息
- [ ] 编译通过

---

## T10: 安全配置 + 菜单权限

### 输入契约
- T1 的菜单和权限 SQL
- 现有 SecurityConfig

### 输出契约
- 更新 `SecurityConfig.java`: 添加 `/api/public/wo/**` 到匿名白名单
- 验证菜单和权限数据正确

### 实现约束
- 仅添加匿名 API 路径到白名单
- 不修改其他安全配置

### 验收标准
- [ ] `/api/public/wo/**` 可匿名访问
- [ ] `/api/wo/**` 需要登录
- [ ] `/api/mobile/wo/**` 需要登录
- [ ] 编译通过

---

## T11: 前端 API 封装 + i18n

### 输入契约
- T8 的后台 API 接口定义
- 现有前端 API/i18n 编码规范

### 输出契约
- `frontend/src/api/property/workorder.js` - API 封装
- `frontend/src/locales/zh-CN/property.js` - 中文翻译
- `frontend/src/locales/en-US/property.js` - 英文翻译
- 更新 `zh-CN/index.js` 和 `en-US/index.js` 注册新模块
- 更新 `zh-CN/menu.js` 和 `en-US/menu.js` 添加菜单翻译

### 实现约束
- API 使用 `@/utils/request` 封装
- i18n key 命名: `property.workorder.xxx`
- 覆盖: 所有状态标签、表单字段、按钮文案、提示消息

### 验收标准
- [ ] API 封装覆盖所有后台接口
- [ ] 中英文翻译完整
- [ ] i18n 模块正确注册
- [ ] 前端编译通过

---

## T12: 前端工单列表页

### 输入契约
- T11 的 API 和 i18n
- DESIGN 文档的页面布局设计

### 输出契约
- `frontend/src/views/property/workorder/index.vue` - 主容器
- `frontend/src/views/property/workorder/components/StatisticsCards.vue` - 统计卡片
- `frontend/src/views/property/workorder/components/SearchForm.vue` - 搜索表单
- `frontend/src/views/property/workorder/components/WorkOrderTable.vue` - 列表表格

### 实现约束
- 使用 el-table (数据量不大，不需要 vxe-table)
- 统计卡片: 待处理/处理中/已完成/超时 4列
- 搜索: 类型/状态/优先级/关键字/日期范围
- 表格: 工单号/标题/类型/优先级/状态/创建人/处理人/创建时间/操作
- 操作列: 根据状态动态显示可用操作按钮
- Lucide Icons 图标
- `:teleported="false"` 规则
- v-hasPermi 权限控制
- ID prop 类型 [String, Number]

### 验收标准
- [ ] 列表页正常展示和分页
- [ ] 搜索筛选功能正常
- [ ] 统计卡片数据正确
- [ ] 状态标签颜色区分
- [ ] 操作按钮根据状态动态显示
- [ ] 前端编译通过

---

## T13: 前端工单详情 + 时间线

### 输入契约
- T11 的 API
- T12 的主容器

### 输出契约
- `frontend/src/views/property/workorder/components/DetailPanel.vue` - 详情面板
- `frontend/src/views/property/workorder/components/OrderTimeline.vue` - 操作时间线

### 实现约束
- 详情面板: 使用 el-drawer 从右侧滑出
- 基本信息卡片: 工单号/类型/状态/优先级/位置/人员/时间
- 报修扩展卡片: 维修类型/方式/费用(仅报修单显示)
- 图片预览: el-image 组件
- 时间线: el-timeline 组件，按时间正序显示所有操作日志
- 每条日志显示: 操作类型图标/操作人/时间/备注/图片

### 验收标准
- [ ] 详情面板信息展示完整
- [ ] 时间线按时间正序排列
- [ ] 日志图片可预览
- [ ] 报修扩展信息正确显示(仅报修单)
- [ ] 前端编译通过

---

## T14: 前端弹窗组件

### 输入契约
- T11 的 API
- T12/T13 的页面框架

### 输出契约
- `components/WorkOrderForm.vue` - 创建/编辑弹窗
- `components/DispatchDialog.vue` - 派单弹窗
- `components/ProcessLogDialog.vue` - 处理记录弹窗
- `components/VerifyDialog.vue` - 验收弹窗

### 实现约束

**WorkOrderForm.vue**:
- 表单: 类型/子类型/标题/描述/优先级/位置选择/商户/截止时间/图片上传
- 位置选择: 楼栋→楼层→铺位 联动下拉
- 图片上传: 复用 el-upload + /api/file/upload
- 报修扩展: 当类型=REPAIR时显示报修专用字段
- `:teleported="false"` 所有弹出层
- 表单验证: 标题/类型必填

**DispatchDialog.vue**:
- 手动派单: 选择部门→选择人员
- 自动派单: 一键自动分配
- 人员列表从 API 获取

**ProcessLogDialog.vue**:
- 处理备注(必填)
- 图片上传(可选)
- 报修扩展字段(可选): 维修方式/材料费/人工费

**VerifyDialog.vue**:
- 验收结果: 通过/不通过
- 验收备注
- 不通过时备注必填

### 验收标准
- [ ] 创建弹窗表单验证正常
- [ ] 位置选择联动正确
- [ ] 图片上传功能正常
- [ ] 派单弹窗手动/自动两种模式
- [ ] 处理记录弹窗可保存
- [ ] 验收弹窗结果提交正确
- [ ] 所有弹窗内下拉框 teleported=false
- [ ] 前端编译通过

---

## T15: 前后端联调测试

### 输入契约
- T1-T14 全部完成

### 输出契约
- 更新 `docs/工单流转系统/ACCEPTANCE_工单流转系统.md` 测试结果
- 修复联调中发现的问题

### 测试用例

| 编号 | 场景 | 步骤 | 预期结果 |
|------|------|------|---------|
| TC01 | 创建报修工单 | 填写表单→提交 | 工单创建成功，状态=PENDING |
| TC02 | 手动派单 | 选择处理人→确认 | 状态=ASSIGNED，处理人收到通知 |
| TC03 | 自动派单 | 点击自动派单 | 自动选择负载最小的处理人 |
| TC04 | 抢单 | 放入抢单池→处理人认领 | 状态 POOL→ASSIGNED |
| TC05 | 接单处理 | 接单→添加处理记录→完成 | ASSIGNED→PROCESSING→COMPLETED |
| TC06 | 验收通过 | 选择通过→确认 | COMPLETED→VERIFIED |
| TC07 | 验收不通过 | 选择不通过→填原因 | COMPLETED→PROCESSING(返工) |
| TC08 | 关闭归档 | 关闭工单 | VERIFIED→CLOSED |
| TC09 | 挂起恢复 | 挂起→恢复 | PROCESSING→SUSPENDED→PROCESSING |
| TC10 | 转单 | 转给其他人 | PROCESSING→ASSIGNED(新处理人) |
| TC11 | 催办 | 发送催办 | 处理人收到催办通知 |
| TC12 | 审批流程 | 提交审批→通过 | PENDING→PENDING_APPROVAL→ASSIGNED |
| TC13 | 匿名提交 | 扫码提交→用查询码查询 | 生成工单+查询码 |
| TC14 | 统计数据 | 查看统计卡片 | 各状态数量正确 |
| TC15 | 搜索筛选 | 按类型/状态/关键字搜索 | 结果正确 |

### 验收标准
- [ ] 所有 15 个测试用例通过
- [ ] 工单全生命周期流转正常
- [ ] 通知发送正确
- [ ] 权限控制有效
- [ ] 页面无控制台错误
- [ ] 后端无异常日志

---

## 工作量评估

| 任务 | 预计复杂度 | 依赖 |
|------|-----------|------|
| T1: 数据库脚本 | 低 | 无 |
| T2: Entity+Mapper | 中 | T1 |
| T3: 核心Service | 高 | T2 |
| T4: 派单Service | 中 | T2 |
| T5: 日志Service | 低 | T2 |
| T6: 工作流回调 | 中 | T3 |
| T7: 通知模板 | 低 | T3 |
| T8: 后台Controller | 中 | T3,T4,T5,T6,T7 |
| T9: 移动端+匿名API | 中 | T8 |
| T10: 安全配置 | 低 | T8 |
| T11: 前端API+i18n | 低 | T10 |
| T12: 列表页 | 中 | T11 |
| T13: 详情+时间线 | 中 | T11 |
| T14: 弹窗组件 | 高 | T12,T13 |
| T15: 联调测试 | 中 | T1-T14 |

## 并行策略

```
阶段1: T1 (数据库)
阶段2: T2 (Entity+Mapper)
阶段3: T3, T4, T5 (Service层 - 可并行)
阶段4: T6, T7 (集成层 - 可并行)
阶段5: T8 (后台Controller)
阶段6: T9, T10 (扩展API+安全 - 可并行)
阶段7: T11 (前端基础)
阶段8: T12, T13 (列表+详情 - 可并行)
阶段9: T14 (弹窗组件)
阶段10: T15 (联调测试)
```
