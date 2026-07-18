# DESIGN — 自营价格体系统一改造

> 创建: 2026-05-07

## 一、现状问题汇总

### 1.1 税率存储格式不一致

| 表 | tax_rate 列类型 | 最大值 | 设计意图 | 代码处理 |
|---|---|---|---|---|
| self_purchase_contract_item | DECIMAL(5,2) | 999.99 | 百分比(13.00) | 无计算 |
| self_purchase_order_item | DECIMAL(5,4) | 9.9999 | 小数(0.1300) | 直接乘 ×taxRate |
| self_purchase_return_item | DECIMAL(5,4) | 9.9999 | 小数(0.1300) | 直接乘 ×taxRate |
| self_inbound_item | DECIMAL(5,4) | 9.9999 | 小数(0.1300) | ÷100 后使用 |
| sales_item | DECIMAL(6,4) | 99.9999 | 歧义 | ÷100 后使用 |

### 1.2 税额计算逻辑错误

采购订单/退货使用**正向乘法**：
```
taxAmount = grossAmount × taxRate
netAmount = grossAmount - taxAmount
```
但 `unit_price` 含义为"单价(含税)"，`grossAmount = qty × 含税单价` 是含税金额。
从含税金额直接乘税率得出税额是**错误的**（结果偏大）。

正确公式（反向拆税法）：
```
netAmount = grossAmount ÷ (1 + taxRate)
taxAmount = grossAmount - netAmount
```

**示例**：含税总额1130元，税率13%
- 错误（正向）：税额 = 1130 × 0.13 = 146.90, 净额 = 983.10
- 正确（反向）：净额 = 1130 ÷ 1.13 = 991.15, 税额 = 138.85

### 1.3 字段命名不一致

| 概念 | 合同明细 | 入库明细 | 订单/退货明细 |
|---|---|---|---|
| 含税单价 | purchasePriceTax | taxInclusivePrice | unitPrice |
| 去税单价 | purchasePriceNoTax | taxExclusivePrice | 无 |
| 零售价 | retailPrice | retailPrice | 无 |
| 批发价 | wholesalePrice | 无 | 无 |

### 1.4 精度控制不一致

| 模块 | 单价精度 | 金额精度 | 税率精度 |
|---|---|---|---|
| 采购订单/退货 | 无显式控制 | 无显式控制 | 无 |
| 采购入库 | scale 4 | scale 4 | scale 6 |
| 销售 | scale 4 | scale 2 | scale 4 |
| 成本引擎 | — | scale 4 | — |

---

## 二、统一标准

### 2.1 税率统一

**存储格式**：百分比整数+两位小数，如 `13.00` 代表 13%

| 列 | 统一类型 |
|---|---|
| self_purchase_contract_item.tax_rate | DECIMAL(5,2) — 不变 |
| self_purchase_order_item.tax_rate | DECIMAL(5,2) — 从(5,4)变更 |
| self_purchase_return_item.tax_rate | DECIMAL(5,2) — 从(5,4)变更 |
| self_inbound_item.tax_rate | DECIMAL(5,2) — 从(5,4)变更 |
| sales_item.tax_rate | DECIMAL(5,2) — 从(6,4)变更 |

**代码处理**：统一先除以100转为小数因子再参与计算

### 2.2 字段命名统一

| 统一名称 | 含义 | 适用层级 |
|---|---|---|
| taxInclusivePrice | 含税单价 | 明细 |
| taxExclusivePrice | 去税单价（由含税单价和税率计算得出） | 明细 |
| retailPrice | 零售价 | 明细 |
| wholesalePrice | 批发价 | 仅合同明细 |
| grossAmount | 含税金额 = taxInclusivePrice × qty | 明细/汇总 |
| netAmount | 去税金额 = grossAmount ÷ (1+taxRate) | 明细/汇总 |
| taxAmount | 税额 = grossAmount - netAmount | 明细/汇总 |
| taxRate | 税率（百分比格式，13.00=13%） | 明细/汇总 |

### 2.3 计算公式统一

全部采用**反向拆税法**：

```
含税金额 = 含税单价 × 数量                          精度: scale 2
税率因子 = 税率 ÷ 100                               精度: scale 4
去税金额 = 含税金额 ÷ (1 + 税率因子)                 精度: scale 2
税额     = 含税金额 - 去税金额                       精度: scale 2
去税单价 = 去税金额 ÷ 数量                           精度: scale 4
```

### 2.4 精度统一

| 项目 | 精度 | 数据库类型 |
|---|---|---|
| 单价（含税/去税/零售/批发） | 4位小数 | DECIMAL(14,4) |
| 总额（含税/去税/税额） | 2位小数 | DECIMAL(14,2) |
| 税率 | 2位小数 | DECIMAL(5,2) |
| 税率因子（中间值） | 4位小数 | 不存储 |
| 数量 | 整数 | INT |
| 库存均价/成本 | 4位小数 | DECIMAL(14,4) |
| 折扣率 | 2位小数 | DECIMAL(5,2) |

---

## 三、变更清单

### 3.1 数据库DDL

```sql
-- 统一 tax_rate 为 DECIMAL(5,2)
ALTER TABLE self_purchase_order_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL;
ALTER TABLE self_purchase_return_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL;
ALTER TABLE self_inbound_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL;
ALTER TABLE sales_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL;

-- 合同明细字段重命名
ALTER TABLE self_purchase_contract_item CHANGE COLUMN purchase_price_tax tax_inclusive_price DECIMAL(14,4) DEFAULT 0;
ALTER TABLE self_purchase_contract_item CHANGE COLUMN purchase_price_no_tax tax_exclusive_price DECIMAL(14,4) DEFAULT 0;
ALTER TABLE self_purchase_contract_item MODIFY COLUMN amount DECIMAL(14,4) DEFAULT 0;

-- 订单明细增加含税/去税单价
ALTER TABLE self_purchase_order_item CHANGE COLUMN unit_price tax_inclusive_price DECIMAL(14,4) NOT NULL DEFAULT 0;
ALTER TABLE self_purchase_order_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '去税单价';

-- 退货明细增加含税/去税单价
ALTER TABLE self_purchase_return_item CHANGE COLUMN unit_price tax_inclusive_price DECIMAL(14,4) NOT NULL DEFAULT 0;
ALTER TABLE self_purchase_return_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '去税单价';

-- 入库明细 unit_price 保持兼容，含税/去税单价已存在
-- (tax_inclusive_price, tax_exclusive_price 已在之前的DDL中添加)
```

### 3.2 后端代码变更

| 文件 | 变更内容 |
|---|---|
| SelfPurchaseContractItem.java | purchasePriceTax→taxInclusivePrice, purchasePriceNoTax→taxExclusivePrice |
| SelfPurchaseContractItemDTO.java | 同上 |
| SelfPurchaseContractItemVO.java | 同上 |
| SelfPurchaseContractServiceImpl.java | 字段引用更新 + 自动计算去税价 |
| SelfPurchaseOrderItem.java | unitPrice→taxInclusivePrice, +taxExclusivePrice |
| SelfPurchaseOrderItemDTO.java | 同上 |
| SelfPurchaseOrderItemVO.java | 同上 |
| SelfPurchaseOrderServiceImpl.java | 重写calculateTotals/buildOrderItem：反向拆税 + 精度统一 |
| SelfPurchaseReturnItem.java | unitPrice→taxInclusivePrice, +taxExclusivePrice |
| SelfPurchaseReturnItemDTO.java | 同上 |
| SelfPurchaseReturnItemVO.java | 同上 |
| SelfPurchaseReturnServiceImpl.java | 重写calculateTotals/buildReturnItem：反向拆税 + 精度统一 |
| SelfInboundServiceImpl.java | 税率因子精度从6改为4 |
| SelfSalesServiceImpl.java | 税率因子精度确认统一 |

### 3.3 前端代码变更

| 文件 | 变更内容 |
|---|---|
| PurchaseContract.vue | purchasePriceTax→taxInclusivePrice 等 |
| PurchaseOrder.vue | unitPrice→taxInclusivePrice 等 |
| PurchaseReturn.vue | unitPrice→taxInclusivePrice 等 |
| InboundList.vue | 字段名对齐 |
| 各API index.js | 字段名对齐 |

---

## 四、执行顺序

1. **数据库DDL**（手动执行，无数据风险）
2. **后端实体/DTO/VO字段重命名**（编译期校验）
3. **后端Service计算逻辑统一**（反向拆税+精度）
4. **前端字段对齐**
5. **编译验证**
