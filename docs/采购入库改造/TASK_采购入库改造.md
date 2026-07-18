# TASK — 采购入库单据改造 原子任务

> 阶段: Atomize (原子化) | 创建: 2026-05-06 | 状态: 待确认

---

## 任务依赖图

```mermaid
graph TD
    T1[T1: DDL变更脚本] --> T2[T2: Entity更新]
    T2 --> T3[T3: DTO/VO更新]
    T3 --> T4[T4: Service层改造]
    T4 --> T5[T5: Controller层改造]
    T5 --> T6[T6: 前端API层更新]
    T6 --> T7[T7: 列表页重写]
    T4 --> T8[T8: 商品选择弹窗]
    T7 --> T9[T9: 编辑弹窗组件]
    T8 --> T9
    T9 --> T10[T10: 联调验证]
```

---

## T1: DDL变更脚本

**输入契约**: CONSENSUS文档中的数据库变更设计
**输出契约**: SQL脚本文件可直接在测试库执行

### 任务内容
1. 创建 `database/sql/210_self_inbound_enhance_ddl.sql`
2. 包含 self_inbound 表14个新增字段的 ALTER 语句
3. 包含 self_inbound_item 表7个新增字段的 ALTER 语句
4. 包含字段注释

### 验收标准
- [ ] SQL语法正确，可在MySQL执行
- [ ] 字段类型、长度、默认值与DESIGN文档一致
- [ ] 所有字段有COMMENT注释

---

## T2: Entity更新

**前置依赖**: T1
**输入契约**: DDL脚本
**输出契约**: 编译通过的Entity类

### 任务内容
1. 更新 `SelfInbound.java`: 新增14个字段
2. 更新 `SelfInboundItem.java`: 新增7个字段
3. 确保字段命名与数据库列名对应（MyBatis-Plus驼峰转下划线）

### 验收标准
- [ ] 字段类型与DDL一致（Java 8 类型）
- [ ] BigDecimal 用于金额字段
- [ ] Integer 用于数量字段
- [ ] LocalDate 用于日期字段
- [ ] 编译通过

---

## T3: DTO/VO/QueryDTO更新

**前置依赖**: T2
**输入契约**: Entity字段定义
**输出契约**: 编译通过的DTO/VO类

### 任务内容
1. 更新 `SelfInboundDTO.java`: 新增表头字段 + items列表
2. 更新 `SelfInboundItemDTO.java`: 新增明细字段
3. 更新 `SelfInboundQueryDTO.java`: 新增 orderType, storeId, startDate, endDate
4. 更新 `SelfInboundVO.java`: 新增展示字段
5. 更新 `SelfInboundItemVO.java`: 新增展示字段

### 验收标准
- [ ] DTO字段覆盖所有新增表单输入
- [ ] VO字段覆盖所有列表/详情展示
- [ ] QueryDTO支持新的筛选条件
- [ ] 编译通过

---

## T4: Service层改造

**前置依赖**: T3
**输入契约**: 完整的DTO定义
**输出契约**: 业务逻辑正确的Service

### 任务内容
1. 修改 `SelfInboundServiceImpl.create()`:
   - 保存新增字段
   - 自动计算汇总金额（价税合计、零售合计、税额合计、不含税合计）
2. 修改 `SelfInboundServiceImpl.update()`:
   - 支持新增字段的更新
   - 重新计算汇总
3. 新增 `submit(Long id)`:
   - 校验状态为DRAFT
   - 变更为APPROVED
4. 修改 `confirm(Long id)`:
   - 校验状态改为APPROVED（原为DRAFT）
   - 后续库存/账单逻辑不变
5. 新增 `cancel(Long id)`:
   - 校验状态为APPROVED
   - 变更为CANCELLED
6. 修改 `page()`:
   - 支持orderType、storeId、日期范围筛选
7. 新增计算逻辑:
   - 不含税进价 = 含税进价 / (1 + 税率/100)
   - 各项汇总计算

### 验收标准
- [ ] create/update 保存所有新字段
- [ ] 金额计算正确（精度4位存储）
- [ ] 状态流转 DRAFT→APPROVED→CONFIRMED 正确
- [ ] 状态流转 DRAFT→APPROVED→CANCELLED 正确
- [ ] 非法状态操作被拒绝
- [ ] 编译通过

---

## T5: Controller层改造

**前置依赖**: T4
**输入契约**: Service方法定义
**输出契约**: REST API端点

### 任务内容
1. 新增 `POST /{id}/submit` 端点 + @Log + @PreAuthorize
2. 新增 `POST /{id}/cancel` 端点 + @Log + @PreAuthorize
3. 新增 `GET /products` 商品搜索端点（供选择商品弹窗使用）
4. 更新 create/update/page 接口的参数文档

### 验收标准
- [ ] 所有写操作有 @Log 注解
- [ ] 所有操作有 @PreAuthorize 权限注解
- [ ] 商品搜索支持 keyword + supplierId + 分页
- [ ] 编译通过

---

## T6: 前端API层更新

**前置依赖**: T5
**输入契约**: 后端API端点定义
**输出契约**: 前端API调用方法

### 任务内容
1. 更新 `frontend/src/api/self/index.js`:
   - 新增 `submitInbound(id)` 方法
   - 新增 `cancelInbound(id)` 方法
   - 新增 `getInboundProducts(params)` 方法
   - 更新 `createInbound(data)` 参数
   - 更新 `getInboundPage(params)` 参数

### 验收标准
- [ ] API路径与Controller一致
- [ ] 参数格式正确

---

## T7: 列表页重写

**前置依赖**: T6
**输入契约**: API方法
**输出契约**: 功能完整的列表页

### 任务内容
1. 完全重写 `InboundList.vue`
2. 搜索区: 7个筛选项（入库单号、订单类型、供应商、门店、库位、状态、入库日期范围）
3. 工具栏: 新增、删除、导出按钮
4. 表格: 11列 + 操作列
5. 状态标签: 4种颜色
6. 操作按钮: 按状态动态显示
7. 引入 InboundFormDialog 和 ProductSelectDialog

### 验收标准
- [ ] 搜索筛选正确
- [ ] 表格数据展示正确（含新增列）
- [ ] 操作按钮按状态动态显示/禁用
- [ ] 分页正常工作
- [ ] Dialog内下拉使用 `:teleported="false"`
- [ ] 使用 Lucide Icons

---

## T8: 商品选择弹窗

**前置依赖**: T6（可并行于T7）
**输入契约**: getInboundProducts API
**输出契约**: 可复用的商品选择组件

### 任务内容
1. 新建 `ProductSelectDialog.vue`
2. 搜索: SKU代码/条码/名称
3. 表格展示: SKU代码、SKU条码、SKU名称、零售价
4. 多选 + 确认
5. Props: visible, supplierId
6. Emits: select(items)

### 验收标准
- [ ] 搜索功能正确
- [ ] 多选 + 确认返回选中商品数据
- [ ] 弹窗内下拉使用 `:teleported="false"`

---

## T9: 编辑弹窗组件

**前置依赖**: T7, T8
**输入契约**: API方法 + ProductSelectDialog
**输出契约**: 功能完整的编辑弹窗

### 任务内容
1. 新建 `InboundFormDialog.vue`
2. 3个表单分组（单据信息、供应商与关联、入库信息）
3. 汇总栏（实时计算）
4. 可编辑明细表（14列）
5. 选择商品 → 调用 ProductSelectDialog
6. 关联采购订单 → 自动填充供应商和明细
7. 关联合同 → 自动填充合同号和供应商
8. 自动计算不含税价、税额、汇总

### 验收标准
- [ ] 所有表头字段可录入
- [ ] 选择商品后自动填充明细行
- [ ] 关联订单/合同后自动填充
- [ ] 金额实时计算正确
- [ ] 保存/提交功能正常
- [ ] 查看模式下只读
- [ ] Dialog内下拉使用 `:teleported="false"`

---

## T10: 联调验证

**前置依赖**: T9
**输入契约**: 所有组件就绪
**输出契约**: 功能验证通过

### 任务内容
1. 编译后端，执行DDL，启动服务
2. 前端启动开发服务器
3. 按验收标准逐项验证
4. 记录问题并修复

### 验收标准
- [ ] 后端编译通过，服务启动正常
- [ ] 前端编译通过，页面正常加载
- [ ] CONSENSUS文档中所有功能验收项通过
- [ ] 无控制台报错
