# CONSENSUS — 采购入库单据改造

> 阶段: Align → Architect | 创建: 2026-05-06 | 状态: 待确认

---

## 1. 需求描述

对采购入库页面做全面增强，将极简的"查看+确认列表"升级为完整的采购入库单据管理系统，支持完整的单据头信息、含税价分离的明细、规范的审核状态流转和商品选择等效率工具。

---

## 2. 数据模型变更

### 2.1 self_inbound 表新增字段

| 字段名 | 类型 | 说明 | 来源 |
|--------|------|------|------|
| order_type | varchar(20) | 订单类型: NORMAL/URGENT/RETURN | 新增 |
| contract_no | varchar(64) | 合同号（冗余展示） | 关联合同 |
| store_id | bigint | 门店ID | 关联仓库shopId |
| store_name | varchar(100) | 门店名称 | 冗余展示 |
| biz_mode | varchar(20) | 经营方式: PURCHASE/CONSIGNMENT | 新增 |
| original_no | varchar(64) | 原始单号（供应商送货单号） | 新增 |
| valid_date_start | date | 有效期起 | 新增 |
| valid_date_end | date | 有效期止 | 新增 |
| buyer_id | bigint | 买手/采购员ID | 关联用户 |
| buyer_name | varchar(50) | 买手名称 | 冗余展示 |
| total_retail_amount | decimal(14,2) | 零售合计 | 明细汇总 |
| total_tax_amount | decimal(14,2) | 税额合计 | 明细汇总 |
| total_net_amount | decimal(14,2) | 不含税合计 | 明细汇总 |
| dept_name | varchar(100) | 部门名称 | 冗余展示 |

### 2.2 self_inbound_item 表新增字段

| 字段名 | 类型 | 说明 | 来源 |
|--------|------|------|------|
| sku_barcode | varchar(64) | SKU条码 | 商品主数据 |
| order_qty | int | 订货件数（来自采购订单） | 关联订单 |
| order_sub_qty | int | 订货细数 | 关联订单 |
| received_sub_qty | int | 收货细数 | 手工录入 |
| tax_inclusive_price | decimal(14,4) | 含税进价 | 手工录入 |
| tax_exclusive_price | decimal(14,4) | 不含税进价 | 自动计算 |
| retail_price | decimal(14,4) | 零售价 | 商品主数据 |

---

## 3. 状态流转变更

### 当前
```
DRAFT(草稿) → CONFIRMED(已确认) → CANCELLED(已取消)
```

### 改造后
```
DRAFT(草稿) → APPROVED(已审核) → CONFIRMED(已收货)
                                    ↑               ↓
                               CANCELLED(已取消) ←──┘
```

**状态操作权限**:
| 状态 | 可执行操作 |
|------|-----------|
| DRAFT | 编辑、删除、提交审核 |
| APPROVED | 收货确认、取消 |
| CONFIRMED | 查看（已更新库存） |
| CANCELLED | 查看 |

---

## 4. 接口设计

### 4.1 现有接口更新

| 方法 | 路径 | 说明 | 变更 |
|------|------|------|------|
| POST | /self/inbound/create | 新增入库单 | 请求体增加新字段 |
| PUT | /self/inbound/update | 更新入库单 | 请求体增加新字段 |
| GET | /self/inbound/page | 分页列表 | 增加订单类型、门店等筛选 |
| GET | /self/inbound/{id} | 入库详情 | 返回增加新字段 |

### 4.2 新增接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /self/inbound/{id}/submit | 提交审核（DRAFT→APPROVED） |
| POST | /self/inbound/{id}/confirm | 确认收货（APPROVED→CONFIRMED） |
| POST | /self/inbound/{id}/cancel | 取消（APPROVED→CANCELLED） |

### 4.3 查询参数扩展

```java
SelfInboundQueryDTO 新增字段:
- orderType: String     // 订单类型
- storeId: Long         // 门店ID
- startDate: String     // 入库日期起
- endDate: String       // 入库日期止
```

---

## 5. 前端页面规格

### 5.1 列表页

**搜索区**: 入库单号、订单类型、供应商、门店、库位、状态、入库日期范围

**表格列**: 入库单号、订单类型、采购订单号、供应商、门店、库位、总数量、价税合计、零售合计、状态、入库日期、操作

**状态标签**: 草稿(info)、已审核(warning)、已收货(success)、已取消(danger)

**操作按钮（按状态动态显示）**:
- DRAFT: 查看、编辑、提交审核、删除
- APPROVED: 查看、收货、取消
- CONFIRMED: 查看
- CANCELLED: 查看

### 5.2 编辑弹窗

**表单分3组**:
1. 单据信息: 入库单号(自动)、订单类型(必填)、经营方式、原始单号
2. 供应商与关联: 供应商(必填)、采购订单号、合同号、买手
3. 入库信息: 门店(必填)、库位(必填)、入库日期(必填)、订货部门、有效期起止、备注

**汇总栏**: 入货总数量、进货价税合计、零售合计、税额合计、SKU代码定位

**明细表列**: SKU代码、SKU条码、SKU名称、订货件数、订货细数、收货件数、收货细数、含税进价、不含税进价、零售价、税率、价税合计、操作

**明细工具栏**: 选择商品、导入Excel(预留)、导出空表格式(预留)

---

## 6. 验收标准

### 6.1 功能验收

- [ ] 列表页支持7个筛选条件，筛选结果正确
- [ ] 新增入库单：填写完整表头+至少1条明细，保存成功
- [ ] 编辑入库单：仅DRAFT状态可编辑，修改后保存成功
- [ ] 删除入库单：仅DRAFT状态可删除
- [ ] 提交审核：DRAFT→APPROVED 状态变更正确
- [ ] 确认收货：APPROVED→CONFIRMED，库存更新正确
- [ ] 取消：APPROVED→CANCELLED，不影响库存
- [ ] 自动计算：含税进价→不含税进价→税额→价税合计，汇总正确
- [ ] 选择商品弹窗：搜索并选择SKU，自动填充条码、名称、零售价
- [ ] 关联采购订单：选择订单后自动填充供应商、明细行订货数量
- [ ] 关联合同：选择合同后自动填充合同号、供应商

### 6.2 数据验收

- [ ] 所有新增字段入库和回显正确
- [ ] 价税计算精度正确（4位小数存储，2位展示）
- [ ] 确认收货后库存变动正确（调用现有 StockService）
- [ ] 确认收货后应付账款生成正确

### 6.3 UI验收

- [ ] 页面风格与现有自营模块一致
- [ ] 弹窗内下拉组件使用 `:teleported="false"`
- [ ] ID类型 prop 使用 `[String, Number]`
- [ ] 图标使用 Lucide Icons

---

## 7. 技术约束

- Java 8：禁止使用 List.of()、var、switch表达式等
- 禁止软删除：物理删除
- 使用项目统一 Result<T> 响应包装
- 使用 @Log 注解记录操作日志
- 使用 @PreAuthorize 权限控制
- 前端使用项目现有 Element Plus + Lucide Icons

---

## 8. 集成方案

### 8.1 与采购订单集成

选择采购订单后：
1. 自动填充供应商信息
2. 自动带入订单明细行（SKU、订货数量、含税进价）
3. 收货件数默认=订货件数，可修改

### 8.2 与采购合同集成

选择合同后：
1. 自动填充合同号
2. 自动填充供应商信息
3. 可获取合同约定价格作为参考

### 8.3 与库存系统集成

确认收货时（APPROVED→CONFIRMED）：
1. 调用 `ISelfStockService.increaseStock()` 更新库存
2. 生成库存批次记录（SelfStockBatch）
3. 计算加权平均成本
4. 现有逻辑已实现，无需改动

### 8.4 与应付账款集成

确认收货时，现有 `SelfInboundServiceImpl.confirm()` 已处理：
1. 生成应付账款
2. 推送凭证草稿
3. 本次无需改动此部分逻辑
