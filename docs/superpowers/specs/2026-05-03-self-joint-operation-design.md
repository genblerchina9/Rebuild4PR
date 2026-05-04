# 百货零售商场 自营 + 联营 业务整体设计方案

> **日期**：2026-05-03
> **状态**：设计已确认，待审阅后进入实施计划
> **范围**：自营业务从零搭建；联营业务补全报表与付款闭环；底层七大统一域 + 双线管理（物理/业务）+ 23 张统一报表

---

## 0. 文档导航

| 章节 | 内容 |
|------|------|
| §1 总体架构与边界 | 业务定位、设计原则、范围排除 |
| §2 共享 vs 扩展 vs 新建 | 七大统一域 + 13 张自营新表 + 改造影响面 |
| §3 自营业务功能模块 | 25 个子模块（主数据/采购/库存/销售/结算付款 + 联营补充） |
| §4 统一报表清单 | 23 张报表（销售面板/联营/自营/综合）+ 含税/去税口径 |
| §5 菜单结构与权限规划 | 菜单树 / 权限码命名 / 推荐角色 |
| §6 部门双线管理 | 物理线（铺位/仓库）× 业务线（部门）并行模型 |
| §7 阶段路线图 | Phase 0~4，约 6.5 个月，5 个里程碑 |
| §8 决策汇总 + 风险 | 全部决策、风险等级、迁移与协作 |

---

## 1. 总体架构与边界

### 1.1 业务定位

百货零售商场存在三类业务模式并行——本系统聚焦后两类的完善与新建：

| 模式 | 现状 | 本期动作 |
|------|------|---------|
| **租赁** (lease)：商户付租金 | 已具备完整流程 | 不动 |
| **联营** (joint)：商户卖货、商场抽点 | 合同/扣点/月结/销售上报已具备 | **补全报表与付款闭环** |
| **自营** (self-operated)：商场自采自销 | **完全空白** | **从零搭建：商品 → 进 → 销 → 存 → 付** |

### 1.2 核心架构原则

```
┌──────────────────────────────────────────────────────┐
│  上层：综合分析（自营+联营+租赁 横向对比）              │
├──────────────────────────────────────────────────────┤
│ 联营业务域(已有+补充)  │  自营业务域(新建)              │
├──────────────────────────────────────────────────────┤
│  统一中间层（七大统一域）                              │
│  档案/商品/销售/应收应付/收付款/发票/结算               │
├──────────────────────────────────────────────────────┤
│  共享基础能力层                                        │
│  组织·部门·角色·权限·工作流·通知·日志·编码·印章·       │
│  打印模板·资产·品牌·类目·费用项·凭证草稿入口            │
└──────────────────────────────────────────────────────┘
```

**三大不可妥协的设计原则**：

1. **业务域隔离 + 底层统一**：联营/自营业务流程独立，底层主数据/财务/销售四类彻底统一
2. **物理与业务双线贯穿**：所有业务单据同时记录"物理线"（楼层/铺位/仓库）和"业务线"（部门）
3. **报表层公用**：通用指标（销售/客单/退货/毛利等）一套报表 + 业务模式筛选，不为不同业务域重做

### 1.3 范围边界（明确不做）

| 不做 | 原因 |
|------|------|
| POS 收银/打票端 | 已确认延后；预留 `sales_record` 接入 |
| 促销/满减/会员积分 | 已确认延后 |
| 完整 GL 总账与会计期间结转 | 范围聚焦业务账，仅出"凭证草稿"通过现有入口推送给外部财务系统 |
| 商品溯源/追溯码 | 与监管/POS 强相关，延后 |
| 跨门店异地仓库存调拨 | 仅支持单门店内仓间调拨；多门店共享报表是要做的 |
| 工作流按部门分流 | 本期不做（预留扩展） |

---

## 2. 共享 vs 扩展 vs 新建

### 2.1 七大统一域 + 一个独立域

```
统一档案：merchant_info（商户=供应商=合作方，单一概念）
统一商品：merchant_product + merchant_product_sku
统一销售：sales_record + sales_item + sales_payment（X1 重命名）
统一应收应付：bill (direction = RECEIVABLE/PAYABLE)
统一收付款：payment_record (direction = IN/OUT)
统一发票：invoice (type = OUTPUT/INPUT)
统一结算：joint_settlement → 重命名 business_settlement
─────────────────────────────────────────────────
独立业务实体：自营进销存流程（self_*）
```

### 2.2 复用基础能力（不变）

组织/部门/角色/权限、工作流、通知、操作日志、编码规则、印章、打印模板、文件、资产/楼栋/楼层/铺位、品牌库、类目、费用项、凭证草稿入口 —— 全部复用。

### 2.3 七大扩展（在现有表加字段/语义）

#### ① merchant_info（商户=供应商，单一概念）
- **不重命名表**（保持兼容），不加 `partner_roles` 字段
- 业务上"商户/供应商/合作方"都指同一档案；前端按语境换标签
- 仅追加供应商场景必需字段：开户行、税号细化、付款账期、信用额度

#### ② merchant_product / merchant_product_sku（统一商品库）
- 联营商品 + 自营商品 共用此表
- 新增字段：
  - `business_mode`：`JOINT`(联营) / `SELF_OP`(自营)
  - `merchant_id`：归属合作方（联营=商户ID；自营=NULL，因商场自有）
  - `dept_id`：商品归属管理部门
  - `purchase_price`：参考进价（自营必填，联营可选）
  - `retail_price`：标准零售价（自营必填，联营可选作为参考价）
  - `manage_inventory`：是否管理库存（自营=1，联营=0）
  - `costing_method`：核算方式（自营必填 FIFO/WA，联营 NULL）
  - `default_tax_rate`：默认税率（含税/去税计算依据）
- `merchant_product_sku` 增加 `style_code`（款式码）和 `tax_rate` 覆盖

#### ③ sales_record / sales_item / sales_payment（统一销售）
- X1 方案：`merchant_sales_report` 重命名 → `sales_record`，旧数据迁移
- `sales_record` 关键字段：`business_mode`、`partner_id`、`contract_id`、`org_id`、`store_id`、`shop_id`、`dept_id`、销售时间、总金额（含税/去税）
- `sales_item`：SKU 级明细（实际售价、数量、折扣、扣点率快照、税率、含税金额、税额、去税金额）
- `sales_payment`：现金/卡/扫码支付方式拆分
- 后期 POS 接入直接写这套表

#### ④ bill（统一应收应付）
- 加 `direction`：`RECEIVABLE`(应收) / `PAYABLE`(应付)
- 加 `bill_source`：`LEASE_FEE` / `JOINT_SETTLEMENT` / `SELF_PURCHASE` / `UNIFIED_CASHIER`
- 加 `partner_id`、`dept_id`
- 含税/去税四字段
- 老数据全部默认 RECEIVABLE，无破坏

#### ⑤ payment_record（统一收付款）
- 加 `direction`：`IN`(收款) / `OUT`(付款)
- 加 `payment_kind`：现金/银行/支票/抵扣
- 加 `dept_id`
- 老数据默认 IN
- 现有 `payment_record_bill` 关联表支持双向

#### ⑥ invoice（统一发票）
- 加 `invoice_type`：`OUTPUT`(销项) / `INPUT`(进项)
- 老数据默认 OUTPUT
- 进项发票勾稽到 `bill (direction=PAYABLE)`

#### ⑦ business_settlement（统一结算）
- `joint_settlement` 重命名为 `business_settlement`
- 加 `business_mode` 字段：覆盖联营月结、代销月结、统一收银月结
- 月结结果产生：① 应收/应付账单（写入 `bill`） ② 凭证草稿

### 2.4 真正新建（自营进销存独有，13 张表）

| 新建实体 | 说明 |
|---------|------|
| `self_warehouse` / `self_warehouse_location` | 自营仓库与库位（与出租仓 `asset_warehouse` 区分） |
| `self_purchase_contract` | 采购合同（含 `purchase_mode`：直采/买断/代销） |
| `self_purchase_order` / `self_purchase_order_item` | 采购订单 |
| `self_inbound` / `self_inbound_item` | 入库单（核心：触发库存与批次） |
| `self_purchase_return` / `self_purchase_return_item` | 采购退货单 |
| `self_stock` | 库存主表（`org_id + warehouse_id + sku_id` 唯一） |
| `self_stock_batch` | 批次明细表（FIFO + 账龄共用） |
| `self_transfer` / `self_transfer_item` | 库存调拨（仓内） |
| `self_stocktaking` / `self_stocktaking_item` | 库存盘点 |
| `self_inventory_loss` | 损溢报告 |
| `self_cost_adjustment` | 暂估成本调整（支撑负库存策略 B） |
| `self_costing_config` | 核算方式配置（类目/SKU 级） |

**说明**：自营**销售单**不新建，走统一 `sales_record`（`business_mode=SELF_OP`）；自营**应付/付款/进项发票**走统一 `bill`/`payment_record`/`invoice` + `direction` 字段。

### 2.5 联营侧本期补充

| 任务 | 说明 |
|------|------|
| 联营进项发票录入与核验 | 商户给商场开票（联营场景商户是销售方）；商场录入并核对结算金额 |
| 联营月结付款流程 | 已有结算单 → 应付账单(`bill`,direction=PAY) → 付款审批 → 付款单(`payment_record`,direction=OUT) → 销账 |
| 联营月结 SKU 级钻取 | 现有 `joint_settlement` 服务补"按 SKU/楼层/品牌/日期钻取销售明细"接口 |

### 2.6 含税/去税口径（底层能力）

#### 数据模型增强
- `sales_item` / `self_inbound_item` / `bill` / `payment_record` / `invoice` / `business_settlement` 必带：
  - `tax_rate`(税率)
  - `gross_amount`(含税额)
  - `tax_amount`(税额)
  - `net_amount`(去税额)
- `merchant_product` 加 `default_tax_rate`，`merchant_product_sku` 可覆盖

#### 报表层切换器
- 每张涉及金额的报表顶部统一 **`口径：[含税][去税]`** 切换器
- 用户偏好持久化（`sys_user_preference`）
- 默认值：业务部门=含税、财务部门=去税

#### 关键派生指标
- 销售额（含税/去税）
- 销售成本（含税/去税）
- **毛利（含税）** = 销售含税 − 成本含税
- **毛利（去税）** = 销售去税 − 成本去税
- **毛利率（去税）** = 毛利去税 / 销售去税
- **税负** = 销项税 − 进项税

### 2.7 多门店实现机制

- 全部业务表带 `org_id`（基础已具备，2026-04-26 完成核心表整改）
- 仓库与库存以 `org_id + warehouse_id + sku_id` 为唯一键
- 跨门店报表通过组织树聚合
- **不做**门店间实物调拨（涉及税务/物流，超出范围）

### 2.8 凭证草稿映射（12 类业务事件）

| 业务事件 | 凭证草稿 |
|---------|---------|
| 自营采购入库 | 借：库存商品/进项税 ｜ 贷：应付账款 |
| 自营销售确认 | 借：银行/应收 ｜ 贷：主营业务收入/销项税 |
| 自营销售出库（成本结转） | 借：主营业务成本 ｜ 贷：库存商品 |
| 联营月结确认 | 借：应收账款-商户(扣点部分) ｜ 贷：主营业务收入-扣点 |
| 联营销售款代收 | 借：银行 ｜ 贷：应付账款-商户(销售款) |
| 租赁统一收银-代收销售款 | 借：银行 ｜ 贷：应付账款-商户 |
| 租赁租金账单 | 借：应收账款-商户 ｜ 贷：主营业务收入-租金 |
| 应付方付款 | 借：应付账款 ｜ 贷：银行 |
| 应收方收款 | 借：银行 ｜ 贷：应收账款 |
| 库存盘亏/盘盈 | 借：待处理财产损溢 ｜ 贷：库存商品（反之） |
| 暂估成本调整 | 借/贷：主营业务成本 ｜ 暂估应付（按差额方向） |
| 进项发票收票 | 勾稽至应付账款（不直接产生凭证） |

凭证草稿推送至现有入口表，由用户后续维护对接外部财务系统的逻辑。

### 2.9 改造影响面预警

需在 Atomize 阶段逐个排查的现有 Controller / Service：

| 现有模块 | 影响 | 优先级 |
|---------|------|-------|
| `MerchantContractController` | 含税字段 + dept_id | 高 |
| `BillApprovalController` / `BillConfirmController` | direction 字段 | 高 |
| `PaymentRecordController` | direction 字段 | 高 |
| `InvoiceController` | type 字段 | 高 |
| `MobileSalesReportController` / `SalesReportController` | sales_record 重构 | 🔴 极高 |
| `MerchantPolicyController` | 费用规则联动 | 中 |
| `JointContractController` / `JointSettlementController` | 含税字段 + dept_id + 重命名 | 高 |
| `ContractMonthlyFeeController` | 含税字段 + dept_id | 中 |
| `AssetShopController` | 加 dept_id | 高 |
| `MerchantProductController` | 加 business_mode/dept_id/进价/核算字段 | 高 |
| 多个 Mapper.xml | bill/payment_record/invoice/sales 查询 | 🔴 极高 |

---

## 3. 自营 + 联营本期 业务功能模块（25 个子模块）

按"主数据 → 采购 → 库存 → 销售 → 结算付款"五大业务域组织，加上联营本期补充模块，共 **25 个子模块**。

### 3.1 主数据域（5 个子模块）

#### 3.1.1 供应商档案
- **复用** `merchant_info`，前端入口名为"供应商档案"；底层与商户档案是同一份数据
- 维护：基本信息、联系人、开户行、税号、付款账期、信用额度
- 关键校验：编码唯一、统一社会信用代码格式校验

#### 3.1.2 自营商品/SKU 管理
- **复用** `merchant_product` / `merchant_product_sku`，列表过滤 `business_mode=SELF_OP`
- 商品维度：商品名、品牌、类目、参考进价、标准零售价、是否管理库存、核算方式、归属部门、税率
- SKU 维度：款式码、规格（颜色/尺寸/口味等多属性）、条码、单位、SKU 默认进价、SKU 标准售价、核算方式覆盖、税率覆盖
- 操作：批量导入（Excel）、上下架、价格变更（保留变价历史）、克隆 SKU

#### 3.1.3 商品类目
- 复用 `base_business_type`，扩展字段 `default_costing_method`
- 树形维护（最多 4 级）；类目级配置默认核算方式

#### 3.1.4 仓库与库位
- 新建 `self_warehouse`：编码、名称、所属门店(`org_id`)、所属部门(`dept_id`)、仓库类型（中央仓/楼层仓/退货仓）、负责人
- 新建 `self_warehouse_location`：库位编码、所属仓库、容量提示
- 一个门店可有多仓；仓库与铺位可挂钩（楼层仓）

#### 3.1.5 核算方式配置
- 全局默认 FIFO；类目级覆盖；SKU 级最终覆盖
- 切换时强制走"切换前置盘点流程"：盘点冻结 → 归并批次为基准 → 生效新方式
- 历史数据不重算，仅影响后续业务

### 3.2 采购域（4 个子模块）

#### 3.2.1 采购合同
- 新建 `self_purchase_contract`：合同号、供应商、采购模式（`purchase_mode`：直采/买断/代销）、起止日期、付款方式、税率、附件
- **工作流接入**：`businessType=PURCHASE_CONTRACT`，新增 `PurchaseContractWorkflowCallback`
- 状态：草稿 → 审批中 → 生效 → 终止/到期

#### 3.2.2 采购订单
- 新建 `self_purchase_order` + `self_purchase_order_item`
- 字段：订单号、关联合同、供应商、订单类型、SKU 明细（数量/进价/税率/金额）、预计到货日、收货仓库
- **工作流接入**：`businessType=PURCHASE_ORDER`（金额超阈值才走审批，阈值由 `sys_config` 配置）
- 状态：草稿 → 待审批 → 已下单 → 部分到货 → 全部到货 → 关闭/取消

#### 3.2.3 采购入库
- 新建 `self_inbound` + `self_inbound_item`
- **核心副作用**（事务内）：
  1. 增加 `self_stock`：数量+ + 重算 `avg_cost`
  2. 写入 `self_stock_batch`：新批次记录（FIFO 基础）
  3. 若有负库存：先冲减负库存，再补正常库存；触发 `self_cost_adjustment` 写入差额
  4. 自动生成应付账单：`bill direction=PAYABLE / bill_source=SELF_PURCHASE`
  5. 推送凭证草稿

#### 3.2.4 采购退货
- 新建 `self_purchase_return` + `self_purchase_return_item`
- 反向操作：扣减库存与对应批次（"退最新批次"或"退指定批次"两种规则，配置可选）
- 联动应付：生成红字应付账单（负向 `bill`），冲减原应付

### 3.3 库存域（7 个子模块）

#### 3.3.1 实时库存查询
- 多维筛选：门店/仓库/类目/品牌/部门/SKU/在库状态
- 列：SKU 编码 / 品名 / 规格 / 数量 / 均价 / 库存金额 / 在途量 / 安全库存 / 状态
- 钻取：SKU → 批次明细 → 入库单/调拨/盘点

#### 3.3.2 库存批次查询
- 直接查 `self_stock_batch`：批次号、入库日期、剩余数量、单价、对应入库单
- 服务于"库存账龄"和 FIFO 出库追溯

#### 3.3.3 库存调拨（仓间）
- 新建 `self_transfer` + `self_transfer_item`
- 流程：发起 → 出库（源仓减）→ 在途 → 入库（目标仓加）
- 调拨费用与运费可选填，影响成本基数（FIFO 维持原批次单价，WA 按到货后均价微调）
- **限制**：仅同一 `org_id` 下不同仓之间；跨门店调拨不允许

#### 3.3.4 库存盘点
- 新建 `self_stocktaking` + `self_stocktaking_item`
- 流程：建立盘点单 → 冻结目标 SKU → 录入实盘 → 生成损溢 → 审批 → 调整库存
- **工作流接入**：`businessType=SELF_INVENTORY_ADJUSTMENT`

#### 3.3.5 损溢管理
- 独立入口 `self_inventory_loss`
- 自动来源：盘点损溢 / 调拨在途丢失 / 退货差异 / 报损录入
- 审批通过后影响库存与凭证

#### 3.3.6 负库存预警
- 看板：当前所有 `self_stock.quantity < 0` 的 SKU 列表 + 累计天数
- 一键操作："查找待补入库" / "强制盘亏"
- 通知：每日 8:00 推送负库存清单给指定角色

#### 3.3.7 暂估成本调整
- 列表 `self_cost_adjustment`：哪笔销售/出库 → 暂估成本与实际入库到货后单价的差额
- 来源：① 负库存出库后真实入库 ② 退货价差 ③ 调拨运费分摊
- 生成对应凭证草稿

### 3.4 销售域（3 个子模块）

#### 3.4.1 销售单录入（后台）
- 写入统一 `sales_record` + `sales_item` + `sales_payment`，`business_mode=SELF_OP`
- **核心副作用**（事务内）：
  1. 扣减 `self_stock`：按 SKU 核算方式取成本（FIFO 跨批次 / WA 用 `avg_cost`）
  2. 库存不足允许出库（负库存策略 B）：标记 `is_estimated_cost=1`
  3. 生成销售收入应收/已收账记
  4. 推送两条凭证草稿（销售收入 + 成本结转）

#### 3.4.2 销售退货
- 在统一 `sales_record` 同表录入（用户决议：销售和退货公用一套表，不区分）
- 反向：库存恢复 + 应收/收款冲减 + 红字凭证草稿

#### 3.4.3 销售流水查询
- 自营 + 联营销售流水统一表，分模式过滤
- 维度：日/月汇总、按门店/仓库/类目/品牌/SKU/销售员/部门
- 自营特有列：成本、毛利、毛利率
- 钻取：销售单 → 销售明细 → 库存批次扣减明细

### 3.5 结算与付款域（3 个子模块）

#### 3.5.1 进项发票管理
- 复用 `invoice` 表，`invoice_type=INPUT`
- 录入：发票号、开票方（供应商）、税额、价税合计、发票影像、对应采购入库单/合同
- 核验：金额与对应应付账单 `bill` 自动匹配；不一致需走"发票差异处理"流程

#### 3.5.2 应付管理 + 付款流程
- 应付列表：统一 `bill direction=PAYABLE` 过滤
- 来源：① 自营采购入库自动生成 ② 联营月结确认后生成 ③ 租赁统一收银月结生成
- 操作：付款申请 → 工作流审批 → 付款单(`payment_record direction=OUT`) → 销账(`payment_record_bill` 关联)
- **工作流接入**：`businessType=SUPPLIER_PAYMENT`，新增 `SupplierPaymentWorkflowCallback`
- **共享给联营月结付款**

#### 3.5.3 代销月结对账
- 复用 `business_settlement`，`business_mode=CONSIGNMENT`
- 流程：每月特定日生成代销 SKU 销售汇总 → 应付供应商款 = Σ(销售数量 × 协议进价) → 商场审核 → 生成应付账单 → 推送供应商对账单

### 3.6 联营本期补充（3 个子模块）

#### 3.6.1 联营月结进项发票录入与核验
- 商户开票给商场，录入 `invoice type=INPUT`
- 自动匹配 `business_settlement` 应付金额；不一致走差异处理

#### 3.6.2 联营付款审批与付款
- 月结确认 → 应付 `bill direction=PAYABLE` → 走与自营一致的付款流程

#### 3.6.3 联营月结销售明细钻取（接口）
- 现有 `joint_settlement` 服务补"按 SKU/楼层/品牌/日期钻取销售明细"接口

### 3.7 模块清单总览

| 业务域 | 子模块数 | 真正新建表 | 复用扩展 |
|-------|---------|-----------|---------|
| 主数据 | 5 | 仓库/库位/核算配置 | 商户/商品/类目 |
| 采购 | 4 | 采购合同/订单/入库/退货 | bill/invoice |
| 库存 | 7 | 库存主表/批次/调拨/盘点/损溢/暂估调整 | — |
| 销售 | 3 | — | sales_record/bill/payment_record |
| 结算付款 | 3 | — | bill/payment_record/invoice/business_settlement |
| 联营补充 | 3 | — | invoice/bill/payment_record/business_settlement |
| **合计** | **25** | **13 张表** | **10 张统一域表**（merchant_info / merchant_product / merchant_product_sku / sales_record / sales_item / sales_payment / bill / payment_record / invoice / business_settlement） |

---

## 4. 统一报表清单（23 张）

### 4.1 设计原则

1. **指标公用，模式作为筛选**：销售/客单/退货/毛利等通用指标，不为不同业务模式重做
2. **业务模式专属报表才独立**：保底/扣点（联营）、库存/进销存（自营）按职能区分独立菜单
3. **底层数据一套**：实时层 `sales_record` + 历史快照 `sales_summary_daily`，每日凌晨跑批结转
4. **口径双轨**：所有金额报表内置"含税 / 去税"切换器

### 4.2 实时 + 历史快照机制

```
当日 0:00 ~ 现在 → 查 sales_record + sales_item（实时聚合）
昨日及更早       → 查 sales_summary_daily（每日凌晨结转的快照）
报表层 UNION 后返回，业务无感
```

#### `sales_summary_daily` 核心字段
| 字段 | 说明 |
|------|------|
| `org_id` / `store_id` / `dept_id` | 多门店 / 业务部门 |
| `sale_date` | 业务日期 |
| `business_mode` | JOINT / SELF_OP / LEASE_UNIFIED |
| `partner_id` / `brand_id` / `category_id` / `floor_id` / `shop_id` / `sku_id` | 维度 |
| `sales_qty` / `return_qty` / `net_qty` | 数量 |
| `sales_gross` / `sales_net` / `sales_tax` | 销售（含税/去税/税额） |
| `return_gross` / `return_net` / `return_tax` | 退货 |
| `cost_gross` / `cost_net` / `cost_tax` | 成本（自营有；联营 NULL） |
| `commission_rate` / `commission_amount` | 扣点（联营有） |
| `gross_profit_gross` / `gross_profit_net` | 毛利双口径 |
| `order_count` / `customer_count` / `unit_per_customer` | 订单/客单/连带率 |

跑批：T+1 凌晨 02:00；失败重试 3 次；通过 `JobLogController` 现有定时任务体系管理。

### 4.3 报表清单

#### 第一组：通用销售类（8 张，按 `business_mode` 筛选/分组）

| 编号 | 报表 | 关键维度 | 关键指标 |
|------|------|---------|---------|
| **R1** | 销售日报 | 日期×门店×楼层×商户×品牌×部门×业务模式 | 销售/退货/净销/订单数/客单价/扣点/毛利 |
| **R2** | 销售月报 | 月×门店×商户/品牌×部门×业务模式 | 同 R1 + 同比 / 环比 / 累计 |
| **R3** | 销售明细自定义查询 | 13+ 字段自由组合 | 全字段；保存模板；定时推送 |
| **R4** | 销售排行 | 商户/品牌/楼层/SKU/部门 TOP-BOTTOM | 销售额/坪效/客单/同比/贡献度 |
| **R5** | 楼层/类目销售结构 | 楼层×业态类目 | 销售占比/坪效/商户数/同比 |
| **R6** | 客单价 / 连带率分析 | 期间×门店×楼层×品牌 | 订单数/客单价/连带率/分时段 |
| **R7** | 退货分析 | 期间×门店×品牌×SKU×退货原因 | 退货数量/金额/退货率/原因 TOP |
| **R8** | 销售趋势分析 | 时间序列 | 同比/环比/年累计/季节性曲线 |

#### 第二组：联营专属（4 张）

| 编号 | 报表 | 业务价值 |
|------|------|---------|
| **R9** | 扣点收入汇总（含税/去税） | 期间×门店×楼层×商户×品牌的扣点收入 |
| **R10** | 保底执行情况 | 商户保底达成、未达差额追收、连续未达预警 |
| **R11** | 联营月结进度看板 | 月结状态（待结/待开票/待付款/已付款/超期）+ 红黄灯 |
| **R12** | 联营商户经营驾驶舱 | 单商户全景 |

#### 第三组：自营专属（7 张）

| 编号 | 报表 | 业务价值 |
|------|------|---------|
| **R13** | 实时库存查询 | 多维筛选 + SKU 级钻取批次 |
| **R14** | 库存批次 / 库龄分析 | 长龄库存预警（>90/180/365 天） |
| **R15** | 库存周转分析 | 周转天数/周转率/呆滞 SKU TOP |
| **R16** | 自营毛利分析（含税/去税） | 期间×门店×品牌/类目/SKU 毛利、毛利率 |
| **R17** | 进销存日 / 月报 | 期初+采购+销售+其他变动+期末 |
| **R18** | 采购应付汇总 | 待付/已付应付账款；账期分组；逾期预警 |
| **R19** | 供应商对账单（可打印） | 单供应商月度对账 |

#### 第四组：综合分析（4 张）

| 编号 | 报表 | 业务价值 |
|------|------|---------|
| **R20** | 商场总销售对比 | 联营+自营+租赁三模式销售/收入对比；门店间对比 |
| **R21** | 业务结构占比 | 销售/收入/利润 按业务模式占比 |
| **R22** | 坪效综合分析 | 全铺位坪效；联营/自营/租赁混合统计 |
| **R23** | 经营驾驶舱 | 高管看板：实时数 + 月度进度 + 关键预警 + 同比变化 |

### 4.4 报表共性能力

| 能力 | 说明 |
|------|------|
| **口径切换** | 含税/去税切换；用户偏好持久化 |
| **时间粒度** | 日 / 周 / 月 / 季 / 年 / 自定义 |
| **多门店** | 单门店/多门店/全部 |
| **业务模式筛选** | 通用报表内置；专属报表强制 |
| **导出** | Excel/CSV 必备；R11/R19 支持 PDF（可打印） |
| **保存模板** | R3 / R7 / R16 支持私人/共享 |
| **定时推送** | R1/R2/R8/R11/R23 支持邮件订阅 |
| **下钻** | 行点击 → 下钻最多 3 级 |
| **导出审计** | **每次导出**记录到 `report_export_log` 表：报表ID/筛选条件 JSON/导出格式/导出人/导出时间/IP/数据行数；R4/R9/R16/R18/R19/R23 强制留痕 |
| **权限码** | 每张报表独立 `report:r1` ~ `report:r23` |

### 4.5 性能与底层方案

- 快照表：`sales_summary_daily` + `inventory_summary_daily`（自营每日库存快照）
- 联合索引：`(org_id, sale_date, business_mode, partner_id)` / `(org_id, sale_date, sku_id)`
- 报表服务独立：`report` 包下子包 `report.sales` / `report.joint` / `report.self` / `report.composite`
- 缓存：仪表盘类报表（R1/R11/R23）页面级缓存 5 分钟；明细查询不缓存
- 大数据量保护：自定义查询单次返回上限 5 万行，超出强制走异步导出

---

## 5. 菜单结构与权限规划

### 5.1 菜单全景（仅展示变更部分）

```
[根菜单 - 已有不动]
├── 工作台
├── 招商管理
├── 资产管理
├── 物业管理
├── ...

[需要扩展]
├── 联营管理 (已有)
│   ├── 联营合同 [已有]
│   ├── 销售上报 [已有]
│   ├── 月结对账 [已有]
│   ├── 进项发票核验 [新增]                    joint:invoice:verify
│   ├── 付款管理 [新增 - 复用统一付款]          joint:payment:manage
│   └── 基础设置 [已有]

[全新顶级菜单：自营管理]
├── 自营管理
│   ├── 主数据
│   │   ├── 供应商档案 [复用]                  self:partner:list
│   │   ├── 自营商品 [复用]                    self:product:list
│   │   ├── 商品类目                           self:category:list
│   │   ├── 仓库管理                           self:warehouse:list
│   │   └── 核算方式配置                       self:costing:config
│   ├── 采购管理
│   │   ├── 采购合同                           self:purchase:contract
│   │   ├── 采购订单                           self:purchase:order
│   │   ├── 采购入库                           self:inbound:list
│   │   └── 采购退货                           self:purchase:return
│   ├── 库存管理
│   │   ├── 实时库存                           self:stock:realtime
│   │   ├── 库存批次                           self:stock:batch
│   │   ├── 库存调拨                           self:transfer:list
│   │   ├── 库存盘点                           self:stocktake:list
│   │   ├── 损溢管理                           self:loss:list
│   │   ├── 负库存预警                         self:stock:negative
│   │   └── 暂估成本调整                       self:cost:adjustment
│   ├── 销售管理
│   │   └── 销售单录入                         sales:order:create
│   └── 结算付款
│       ├── 进项发票管理                       self:invoice:input
│       ├── 应付账款                           self:payable:list
│       ├── 付款审批                           self:payment:approve
│       ├── 付款单                             self:payment:list
│       └── 代销月结对账                       self:consign:settle

[全新顶级菜单：报表中心]
├── 报表中心
│   ├── 销售面板 (R1-R8)                       report:r1 ~ report:r8
│   ├── 联营专项 (R9-R12)                      report:r9 ~ report:r12
│   ├── 自营专项 (R13-R19)                     report:r13 ~ report:r19
│   └── 综合分析 (R20-R23)                     report:r20 ~ report:r23
```

### 5.2 改造现有菜单（无新增菜单项，仅功能增强）

| 现有菜单 | 改造点 |
|---------|-------|
| 商户档案 | 列表筛选增加"是否包含供应商业务" |
| 应收账单（财务） | 表头加"方向"列；筛选支持按 RECEIVABLE 显示（保持原行为） |
| 收款记录 | 同上，默认筛选 IN |
| 发票管理 | 加"销项/进项"切换标签 |
| 销售上报（联营） | 后端写入改为统一 `sales_record`（前端表现不变） |

### 5.3 权限码规划

**命名规约**：`{业务域}:{资源}:{操作}` 三段式

| 权限码前缀 | 用途 | 示例 |
|----------|------|------|
| `self:*` | 自营业务 | `self:purchase:contract:create` |
| `joint:*` | 联营业务（含新增的发票核验/付款） | `joint:invoice:verify` |
| `report:rN` | 报表（每张报表独立权限） | `report:r9`, `report:r16` |
| `sales:*` | 统一销售 | `sales:order:create`, `sales:order:return` |
| `bill:*` | 应收应付（已有，扩展支持 PAY 方向） | `bill:pay:approve`（新） |
| `payment:*` | 统一收付款（已有，扩展支持 OUT） | `payment:out:create`（新） |

操作动词标准：`list` / `view` / `create` / `edit` / `delete` / `submit` / `approve` / `reject` / `export` / `print`

### 5.4 推荐角色与权限对照（参考方案）

| 角色 | 主要权限 |
|------|---------|
| **采购员** | `self:purchase:*`、`self:partner:list:view`、`self:product:view`、`report:r17`/`r18` |
| **仓管员** | `self:inbound:*`、`self:transfer:*`、`self:stocktake:*`、`self:stock:*:view`、`self:loss:*`、`report:r13`/`r14` |
| **自营销售员** | `sales:order:*`、`self:stock:realtime:view`、`self:product:view`、`report:r1`/`r2` |
| **自营运营经理** | `self:*` 全部 + `report:r13~r19` 全部 |
| **联营运营** | `joint:*`、`sales:order:view`、`report:r1~r12` |
| **联营招商** | `joint:contract:*`、`merchant:*`、`report:r4`/`r5`/`r10`/`r12` |
| **财务** | `bill:*`、`payment:*`、`self:invoice:*`、`joint:invoice:verify`、`self:consign:settle:*`、`report:r9`/`r11`/`r16~r19` |
| **门店店长** | 本门店所有读权限 + `report:r1~r8`/`r20~r23`（限本门店） |
| **集团高管** | 全报表读权限 `report:r1~r23`（多门店聚合） |

### 5.5 数据权限（四层叠加）

```
Tier 1: 组织维度（org_id）        — 多门店隔离
Tier 2: 部门维度（dept_id）       — 业务管理线
Tier 3: 业务对象操作范围           — 类目+品牌精度，READ/WRITE 分开
Tier 4: 资产资源范围（铺位/仓库）  — 物理资源约束
```

**数据范围策略枚举**（基于现有 `RoleService` 扩展）：
- `ALL`（全部）
- `ORG_TREE`（按组织树）
- `DEPT_AND_SUB`（本部门及下级部门）⭐ 新增
- `DEPT_ONLY`（仅本部门）⭐ 新增
- `SELF_ONLY`（仅本人创建）⭐ 新增

### 5.6 业务对象操作范围（用户/部门级）

新建 `sys_user_scope` 表：

| 字段 | 说明 |
|------|------|
| `holder_type` | `USER` / `DEPT`（两级支持） |
| `holder_id` | 持有人 ID |
| `scope_type` | `CATEGORY` / `BRAND`（类目+品牌精度） |
| `scope_id` | 业务对象 ID |
| `permission_type` | `READ` / `WRITE`（分开配置） |

**权限解析顺序**：
1. **部门默认范围** → 部门下所有用户共享
2. **用户级覆盖范围** → 个人特殊配置（覆盖部门）

**默认行为**：用户没有任何 scope 记录 → 可操作全部（向下兼容）；有记录 → 限制在记录范围内。

写操作时校验：当前用户能否操作此 SKU/品牌/品类，校验失败拒绝。

---

## 6. 部门双线管理

### 6.1 核心理念

**部门 = 业务管理线，铺位/仓库 = 物理管理线**——两条线都是商场组织的不同切面，必须并行贯穿全部业务。

### 6.2 数据模型层面

#### 物理线 ↔ 业务线 关联
- `asset_shop`（铺位）增加 `dept_id`：每个铺位归属一个责任管理部门
- `asset_floor`（楼层）增加 `dept_id`：楼层级别管理责任部门（可选）
- `self_warehouse`（仓库）增加 `dept_id`：每个仓库归属一个管理部门

> 关系约束：一个部门可管理多个铺位/仓库；一个铺位/仓库归属一个部门。

#### 商品/SKU 关联管理部门
- `merchant_product` 增加 `dept_id`：商品的责任管理部门（采购部 / 服装部 / 化妆品部 ...）
- 联营商品：`dept_id` = 商户对接的招商/运营部门
- 自营商品：`dept_id` = 采购该品类的部门

#### 业务单据 双标签
所有业务单据**同时**记录两条线：

| 单据 | 物理线 | 业务线 |
|------|-------|-------|
| 销售单 `sales_record` | `shop_id` / `floor_id` / `org_id` | `dept_id` |
| 采购入库 `self_inbound` | `warehouse_id` / `org_id` | `dept_id` |
| 库存调拨 `self_transfer` | `from_warehouse_id` / `to_warehouse_id` | `dept_id` |
| 联营月结 `business_settlement` | `shop_id` | `dept_id` |
| 应付应收 `bill` | `shop_id`（如适用） | `dept_id` |
| 付款单 `payment_record` | — | `dept_id` |

`dept_id` 写入规则：**优先从业务对象（铺位/仓库/商品）的责任部门继承**；继承不到时取当前用户 `sys_user.dept_id`。

### 6.3 报表层面

通用报表的"维度"列表增加：
- 部门（多级树）
- 物理位置（楼层/铺位/仓库）
- 商品归属部门

每张销售/采购/库存/毛利报表都支持**双视角切换**：

| 视角 | 维度示例 | 用途 |
|------|---------|------|
| 物理视角 | 楼层 → 铺位 → 销售员 | 招商运营关心 |
| 业务视角 | 部门 → 子部门 → 商品类目 | 业务考核关心 |
| 混合视角 | 部门 × 楼层交叉 | 综合分析 |

### 6.4 数据权限层面

数据范围策略增加：
- `DEPT_AND_SUB`（本部门及下级）
- `DEPT_ONLY`（仅本部门）

这两条与现有的 `ORG_TREE` / 资源权限 **正交叠加**，不冲突。

---

## 7. 阶段路线图

### 7.1 总体路线

```mermaid
gantt
    title 自营+联营建设路线图
    dateFormat YYYY-MM-DD
    axisFormat %m/%d
    section Phase 0
    数据结构改造与基础设施      :p0, 2026-05-15, 55d
    section Phase 1
    联营报表+付款闭环           :p1, after p0, 35d
    section Phase 2
    自营主数据+采购+库存核心    :p2, after p1, 50d
    section Phase 3
    自营销售+结算+自营报表      :p3, after p2, 35d
    section Phase 4
    综合分析+凭证草稿          :p4, after p3, 15d
    section Phase 5（范围外）
    POS / 促销 / 会员          :p5, after p4, 90d
```

总周期：**约 6.5 个月**（Phase 0~4），每个 Phase 末有验收检查点，未通过则不进入下一阶段。

### 7.2 Phase 0 · 数据结构改造与基础设施（≈55 天）

| 项 | 内容 |
|---|------|
| **目标** | 七大统一域 + 部门维度 + 含税/去税口径全部就绪，现有功能完全不受影响 |
| **核心交付** | ① `merchant_info` / `merchant_product` / `merchant_product_sku` 字段扩展（含 dept_id） ② X1 改造：`merchant_sales_report` → `sales_record/sales_item/sales_payment` ③ `bill` / `payment_record` / `invoice` 加方向/类型字段 ④ `joint_settlement` → `business_settlement` 重命名 ⑤ 含税/去税四字段全部业务表补充 ⑥ 全部业务表加 `dept_id` ⑦ 铺位/仓库/商品的部门归属初始化迁移脚本 ⑧ `sys_user_scope` 表 + 权限解析服务 ⑨ `sales_summary_daily` 快照表 + 跑批任务 ⑩ 凭证草稿推送接口骨架 |
| **改造影响** | 8~10 个现有 Controller / Mapper（§2.9）需逐个回归测试 |
| **数据迁移** | 老 `merchant_sales_report` 数据 → 新 `sales_record`；老 `bill` direction 默认 RECEIVABLE；老 `payment_record` direction 默认 IN；老 `invoice` type 默认 OUTPUT；dept_id 全表回填 |
| **验收** | 现有租赁/招商/账单/收款/发票全部回归通过；快照跑批稳定运行 7 天；导出审计表可用 |
| **风险** | 销售模型重构涉及面广；需要严格的回归测试用例集 |

### 7.3 Phase 1 · 联营报表 + 付款闭环（≈35 天）

| 项 | 内容 |
|---|------|
| **目标** | 联营业务完整闭环（合同→销售→月结→开票→付款），通用销售报表 + 联营专项报表上线 |
| **核心交付** | ① 进项发票录入核验（联营） ② 联营月结 → 应付账单 → 付款审批 → 付款单 → 销账 ③ 工作流接入：`SUPPLIER_PAYMENT` ④ 通知模板：`PAYMENT_*` 系列 ⑤ 通用销售报表 R1~R8（8 张） ⑥ 联营专项报表 R9~R12（4 张） ⑦ 报表权限码 + 导出审计 |
| **依赖** | Phase 0 全部完成 |
| **验收** | 月结-应付-付款全流程联调通过；报表数据与原系统口径核对一致 |

### 7.4 Phase 2 · 自营主数据 + 采购 + 库存核心（≈50 天）

| 项 | 内容 |
|---|------|
| **目标** | 自营进销存核心能力上线，可走通"建档→采购→入库→库存可见" |
| **核心交付** | **主数据**：自营商品/SKU/类目/仓库/核算方式配置；**采购**：合同+订单+入库+退货；**库存**：实时/批次/调拨/盘点+工作流/损溢/负库存预警/暂估调整；**支撑**：编码规则/通知模板/权限码 |
| **依赖** | Phase 0 完成；Phase 1 不强依赖 |
| **验收** | 完整跑通"建档→采购合同→订单→入库→负库存场景→真实入库冲负→暂估调整"全链路；FIFO + WA 双模式核算结果与手工对账一致 |
| **风险** | FIFO 批次出库逻辑复杂；暂估调整与凭证联动需要财务深度参与 |

### 7.5 Phase 3 · 自营销售 + 结算付款 + 自营报表（≈35 天）

| 项 | 内容 |
|---|------|
| **目标** | 自营业务完整闭环，自营报表上线 |
| **核心交付** | ① 销售单后台录入（统一 `sales_record`） ② 销售退货（统一表） ③ 进项发票管理（自营） ④ 应付账款（自营） ⑤ 付款流程（复用 Phase 1） ⑥ 代销月结对账（复用 `business_settlement`） ⑦ 自营专项报表 R13~R19（7 张） |
| **依赖** | Phase 2 完成 |
| **验收** | 自营完整链路；毛利与手工对账一致；负库存策略 B 完整可控 |

### 7.6 Phase 4 · 综合分析 + 凭证草稿落地（≈15 天）

| 项 | 内容 |
|---|------|
| **目标** | 跨业务模式综合分析能力 + 凭证草稿对接外部财务系统 |
| **核心交付** | ① 综合报表 R20~R23（4 张） ② 凭证草稿推送规则全部实现（§2.8 12 类事件） ③ 经营驾驶舱 R23 |
| **依赖** | Phase 1~3 全部完成 |
| **验收** | 综合报表与各业务模式专项报表能交叉核对；凭证草稿可成功推送到既有入口表 |

### 7.7 跨阶段共性事项

| 项 | 说明 |
|---|------|
| **6A 工作流文档** | 每个 Phase 内子任务严格按 6A 流程产出 ALIGNMENT/CONSENSUS/DESIGN/TASK/ACCEPTANCE 文档 |
| **Code Review** | 每个 Phase 完成后调用 `superpowers:code-reviewer` 审计 |
| **回归测试** | Phase 0 改造影响最大，需建立"现有功能回归测试用例集"，每个 Phase 末执行 |
| **数据迁移** | Phase 0 的迁移脚本必须在测试库充分演练，生产环境分步执行 |
| **协作模式** | 复杂阶段（Phase 0/2/3）按 `10-team-collaboration.md` 启用多 Agent 团队协作 |
| **通知模板新增统计** | 总计 ~30 个新模板，分阶段补入数据库 |

### 7.8 关键里程碑

| 里程碑 | 触发条件 | 决策点 |
|--------|---------|-------|
| **M1** Phase 0 完成 | 现有功能回归 100% 通过 | 进入 Phase 1 / 修复后再进 |
| **M2** Phase 1 完成 | 联营完整闭环 + 报表上线 | 业务部门验收 |
| **M3** Phase 2 完成 | 自营进销存可独立跑通 | 财务/仓管联合验收 |
| **M4** Phase 3 完成 | 自营完整闭环 + 自营报表 | 全场景压力测试 |
| **M5** Phase 4 完成 | 综合报表 + 凭证推送 | 整体上线评审 |

---

## 8. 决策汇总 + 关键风险

### 8.1 全部决策汇总

#### 范围与定位
- 业务范围：**自营 + 联营**（POS / 促销 / 会员延后）
- 销售数据来源：**后台录入为主**，预留 POS 接入
- 联营基础流程已具备 → 本期补**报表 + 付款闭环**
- 自营从零搭建：商品 → 进销存 → 销售 → 对账

#### 七大统一域
档案 / 商品 / 销售 / 应收应付 / 收付款 / 发票 / 结算 全部底层统一

#### 自营独立体系
13 张新表（仓库/库位/采购/库存核心/暂估/核算配置）

#### 核算与库存
- **双模式**：FIFO + 加权平均，类目/SKU 级配置，全局默认 FIFO
- **负库存**：Phase 2 用方案 B（允许+补单+暂估调整）；后续升级 C
- **含税/去税**：四字段全部业务表必备

#### 多门店 + 部门双线
- **物理线**：`org_id`(门店) → 楼层 → 铺位 / 仓库
- **业务线**：`dept_id` 全部业务单据贯穿
- **数据权限**：组织 + 部门 + 业务对象 + 资源 四层正交叠加
- **操作范围**：用户级 + 部门级覆盖；类目+品牌精度；READ/WRITE 分开
- **工作流按部门分流**：本期不做

#### 报表
- **23 张统一报表**（销售面板 8 / 联营 4 / 自营 7 / 综合 4）
- 实时层 + 历史快照（每日 T+1 02:00 结转）
- 含税/去税切换器
- **每张独立权限码**
- **6 张高敏感报表强制导出审计**

#### 凭证草稿
- 12 类业务事件 → 凭证草稿，推送至现有入口
- 不做 GL 总账（外部财务系统消费）

#### 路线图（约 6.5 个月）
Phase 0(55天) → Phase 1(35天) → Phase 2(50天) → Phase 3(35天) → Phase 4(15天)

### 8.2 关键风险与缓解

#### 🔴 高风险

| # | 风险 | 缓解措施 |
|---|------|---------|
| 1 | **X1 销售模型重构** 影响 ~10 个现有模块 | 完整回归测试用例集；测试库 3 次演练；**双写过渡**（旧表只读、新表同时写）→ 验证一致 → 切换 → 清理 |
| 2 | **bill/payment_record/invoice 加 direction** 影响财务流程 | 旧数据默认值兼容；Mapper.xml 逐文件排查；财务侧并行验收 |
| 3 | **FIFO 跨批次出库性能** 大量 SKU 时慢 | 联合索引 `(sku_id, warehouse_id, inbound_date)`；批次表按门店分区；Phase 2 末专项压测 |

#### 🟡 中风险

| # | 风险 | 缓解措施 |
|---|------|---------|
| 4 | **负库存策略 B 与凭证草稿一致性** | 销售出库 + 暂估成本写入在同一事务；财务全程参与验收 |
| 5 | **dept_id 数据初始化** | 预建"铺位↔部门"映射表，业务部门确认后批量回填；提供"待归属"清单页面 |
| 6 | **业务对象操作范围切面** 影响所有业务页面 | 默认"未配置 = 全部"兼容；分模块逐步开启校验；提供"我可操作什么"自检页 |

#### 🟢 低风险

| # | 风险 | 缓解措施 |
|---|------|---------|
| 7 | **跨业务模式综合报表口径混淆** | 报表中明确区分"销售口径"/"商场净收入口径"；公式标注；新建报表说明文档 |
| 8 | **核算方式 SKU 级切换** 历史数据影响 | 强制走"切换前置盘点流程"；历史数据不重算 |

### 8.3 关键非功能性需求

| 类别 | 要求 |
|------|------|
| **性能** | sales_summary_daily 跑批 T+1 02:00 起 30 分钟内完成 / 单门店日报 < 2s / 多门店月报 < 5s / 自定义查询单次最多 5 万行 |
| **安全** | 高敏感报表导出审计；部门权限切面默认生效；凭证推送 HTTPS+签名 |
| **可维护性** | 字段含义入字段字典；通用报表服务独立 `report` 包 |
| **可观测性** | 关键定时任务接入 `JobLogController`；负库存预警 / 月结超期 / 付款逾期通知触达 |

### 8.4 数据迁移注意事项（Phase 0 重点）

#### 迁移项清单
1. `merchant_sales_report` → `sales_record` + `sales_item` + `sales_payment`（拆表）
2. `bill` 加 `direction='RECEIVABLE'` 默认
3. `payment_record` 加 `direction='IN'` 默认
4. `invoice` 加 `invoice_type='OUTPUT'` 默认
5. `joint_settlement` → `business_settlement` 重命名
6. 含税/去税字段补全（按现有税率反算）
7. `dept_id` 全表回填（按 `created_by` 用户当前部门）
8. 铺位/仓库/商品的部门归属初始化（业务部门提供映射表）

#### 迁移演练
- **3 次演练**：首次跑通 / 回归通过后 / 上线前夜
- 每次演练保留完整 Rollback 脚本
- **灰度策略**：1 测试门店 → 1 真实门店 → 全部门店

### 8.5 团队协作建议

| 角色 | 职责 |
|------|------|
| **team-lead**（用户） | 协调与决策、关键评审 |
| **backend-dev × 2** | 分担自营改造 / 联营增强 / 数据模型 |
| **frontend-dev × 2** | 报表前端 / 业务页面 |
| **api-tester** | 回归测试用例集 + 数据迁移演练 |
| **财务/业务顾问**（人工） | 负库存方案 / 凭证草稿映射 / 毛利口径 验收 |

#### 协作机制
- 严格 6A 工作流（每个 Phase 内部完整循环）
- 每个 Phase 末调用 `superpowers:code-reviewer`
- 复杂阶段（Phase 0/2/3）按 `10-team-collaboration.md` 启用多 Agent 团队
- 所有关键决策更新到本 spec / CLAUDE.md / 数据字典

---

## 附录 A · 决策点 Q&A 记录

| 决策点 | 选项 | 用户决策 |
|--------|------|---------|
| Q1 范围与重点 | A/B/C/D | A+C：自营从零 + 联营补报表 + 渐进推进 |
| Q2 自营业务形态 | 真自营/直采+代销/+买断/+扣率 | 用户提出更深维度：核算方式 + 负库存策略才是核心；采购模式仅在合同层加 `purchase_mode` 字段 |
| Q3a 核算方式 | FIFO / 加权平均 / 双模式 | **双模式**：FIFO + WA 并行，类目/SKU 配置，全局默认 FIFO |
| Q3b 负库存策略 | A/B/C/D | **方案 B**（允许+补单冲减+暂估调整），后续升级 C |
| Q4 财务深度 | A/B/C | C 升级版：完整结算付款 + 共享体系 + 不可共享则新建 |
| Q5a 销售模型迁移 | X1/X2 | **X1**：彻底重命名 `merchant_sales_report` → `sales_record` |
| Q5b 应收应付改造 | bill 加 direction | 同意 |
| Q5c 商户档案 | partner_roles 字段 / 不区分 | **不区分**：商户=供应商=合作方，单一概念 |
| Q5d 联营付款 | 月结+付款全做 / 仅发票核验+付款 | **仅发票核验+付款**（月结已具备） |
| Q6a 部门标签范围 | 全部业务 / 仅核心 | **全部业务单据加 dept_id**（用户强调部门是必备维度） |
| Q6b 操作范围精度 | 类目/类目+品牌/+SKU | **类目 + 品牌级** |
| Q6c 范围分配主体 | 部门/部门+用户/角色+用户 | **部门 + 用户级覆盖** |
| Q6d 工作流按部门分流 | 做 / 不做 | **不做**（大部分流程不区分部门） |
| Q6e 读写分开 | 不分 / 分开 | **分开**（READ / WRITE 独立配置） |
| Q-Bill `bill` 表命名 | A 重命名 / B 仅加字段 / C 视图 | **A**：`contract_monthly_fee` → `bill`；新增字段 direction / bill_source / partner_id / dept_id / 含税四字段（决策时间：2026-05-03） |

---

## 附录 B · 后续步骤

1. ✅ 本 spec 写入 git
2. ✅ 用户审阅本 spec
3. ✅ 用户批准后调用 `superpowers:writing-plans` 生成实施计划
4. ✅ **Phase 0 全部完成（2026-05-04）**：Plan 0-A（字段层扩展，17 tasks）+ Plan 0-B（销售模型迁移，15 tasks）+ Plan 0-C（部门双线+操作范围，10 tasks）+ Plan 0-D（凭证草稿入口，10 tasks）
5. 🔄 **Phase 1 进行中**：
   - ✅ **Plan 1-A 已完成（2026-05-04）**：联营付款闭环（10 tasks）— 工作流类型、通知模板、菜单权限、付款Service/Controller、工作流回调、月结自动生成应付、单元测试
   - ✅ **Plan 1-B 已完成（2026-05-04）**：进项发票录入核验（8 tasks）— input_invoice 表、按钮权限、通知模板、Entity/Mapper/DTO/VO、Service（录入/核验/差异处理）、Controller、单元测试（8/8通过）
   - ✅ **Plan 1-C 已完成（2026-05-04）**：通用销售报表 R1~R8 + 报表基础设施（8 tasks）— 报表中心菜单（17项）、导出审计表、R1~R8 DTO/VO/Mapper XML/Service/Controller、含税/去税切换、单元测试（11/11通过）
   - ✅ **Plan 1-D 已完成（2026-05-04）**：联营专项报表 R9~R12（7 tasks）— 联营专项菜单（9项）、R9~R12 DTO/VO/Mapper/Service/Controller、扣点汇总/保底追踪/月结看板/商户驾驶舱、进度红黄灯、连续未达预警、单元测试（9/9通过）
