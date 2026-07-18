# ACCEPTANCE — 自营价格体系统一改造

> 创建: 2026-05-07

## 变更文件清单

### 新增文件
| 文件 | 说明 |
|------|------|
| database/sql/220_pricing_system_unify.sql | DDL统一改造脚本 |
| docs/价格体系统一/DESIGN_价格体系统一.md | 设计文档 |

### 后端修改文件
| 文件 | 变更 |
|------|------|
| SelfPurchaseContractItem.java | purchasePriceTax→taxInclusivePrice, purchasePriceNoTax→taxExclusivePrice |
| SelfPurchaseContractItemDTO.java | 同上 |
| SelfPurchaseContractItemVO.java | 同上 |
| SelfPurchaseOrderItem.java | unitPrice→taxInclusivePrice, +taxExclusivePrice |
| SelfPurchaseOrderItemDTO.java | 同上 |
| SelfPurchaseOrderItemVO.java | 同上 |
| SelfPurchaseReturnItem.java | unitPrice→taxInclusivePrice, +taxExclusivePrice |
| SelfPurchaseReturnItemDTO.java | 同上 |
| SelfPurchaseReturnItemVO.java | 同上 |
| SelfPurchaseOrderServiceImpl.java | 重写calculateTotals/buildOrderItem：反向拆税+统一精度 |
| SelfPurchaseReturnServiceImpl.java | 重写calculateTotals/buildReturnItem：反向拆税+统一精度 |
| SelfInboundServiceImpl.java | 精度统一：税率因子scale 6→4, 金额scale 4→2 |
| SelfPurchaseContractItemMapper.xml | SQL字段名更新 |

### 前端修改文件
| 文件 | 变更 |
|------|------|
| ContractItemsTab.vue | purchasePriceTax→taxInclusivePrice等，精度2→4 |
| PurchaseOrder.vue | unitPrice→taxInclusivePrice，计算改为反向拆税 |
| PurchaseReturn.vue | unitPrice→taxInclusivePrice，计算改为反向拆税 |
| merchant/product/index.vue | purchasePriceTax→taxInclusivePrice |

## 统一标准

| 项目 | 统一规范 |
|------|---------|
| 税率存储 | 百分比格式（13.00=13%），DECIMAL(5,2) |
| 计算方法 | 反向拆税：netAmount = grossAmount ÷ (1+taxRate%) |
| 单价精度 | 4位小数 |
| 金额精度 | 2位小数 |
| 税率因子精度 | 4位小数 |
| 含税单价命名 | taxInclusivePrice |
| 去税单价命名 | taxExclusivePrice |

## 修复的Bug

1. **采购订单/退货税额计算错误**：原使用正向乘法（taxAmount = grossAmount × taxRate），已改为反向拆税
2. **精度不统一**：各模块精度标准不一致，已统一为单价scale4、金额scale2

## 验证结果

- [x] 后端 mvn compile 通过
- [x] 前端 vite build 通过
- [ ] 执行DDL脚本（待手动执行）
- [ ] 重启后端联调验证（待执行）

## 待办

1. 执行 `database/sql/220_pricing_system_unify.sql`
2. 重启后端服务验证
3. 前端页面录入测试
