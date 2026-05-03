# CONSENSUS - 销售类型维度

> 任务名称：销售类型维度（销售口径区分）
> 创建日期：2026-04-28
> 状态：已确认

---

## 1. 需求描述

为商户销售数据上报增加**销售类型维度**，使每一笔销售明细都能标注其销售渠道（堂食/外卖/团购等），同时统一小程序端和后台端的简易录入体验，补齐小程序端缺失的功能项。

## 2. 验收标准

### 2.1 数据层

- [ ] `merchant_sales_item` 表新增 `sales_type` VARCHAR(20) 非空字段
- [ ] 拆除 `merchant_sales_report` 表的 `uk_merchant_period` 唯一约束
- [ ] `sys_dict` 新增 `sales_type` 字典类型及默认选项
- [ ] 同商户同日可插入多条销售记录，`transaction_no` 全局唯一

### 2.2 后端接口

- [ ] `SalesItemDTO` 增加 `salesType` 字段
- [ ] `MerchantSalesItem` 实体增加 `salesType` 字段
- [ ] 简易模式提交时，系统按行生成 item（每行含 salesType、quantity、自动计算 unitPrice）
- [ ] 详细模式提交时，item 必须携带 salesType
- [ ] 重复校验逻辑改为仅校验 transaction_no 唯一
- [ ] 小程序提交接口支持 items + payments + attachments

### 2.3 后台管理端

- [ ] 简易模式改为按行录入：每行含销售类型（下拉）+ 数量 + 金额
- [ ] 详细模式商品明细表增加"销售类型"列（下拉选择）
- [ ] 列表页增加"销售类型"筛选条件
- [ ] 详情查看页展示每行的销售类型

### 2.4 小程序端

- [ ] 简易录入改为按行：每行含销售类型 + 数量 + 金额
- [ ] 补充终端号（自动生成，可修改）
- [ ] 补充支付方式选择（多选填金额）
- [ ] 补充小票上传（图片上传，最多5张）
- [ ] 保留合同选择逻辑（单合同自动填充，多合同下拉选择）

### 2.5 一致性

- [ ] 小程序简易录入与后台简易录入的信息项一致
- [ ] 简易模式和详细模式都落地为 `merchant_sales_item`，`sales_type` 在 item 上
- [ ] 两端提报的数据结构对后端是统一的

## 3. 技术方案

### 3.1 数据模型变更

```sql
-- 1. item 表加销售类型
ALTER TABLE merchant_sales_item
  ADD COLUMN sales_type VARCHAR(20) NOT NULL DEFAULT 'OTHER' COMMENT '销售类型';

-- 2. 拆除旧唯一约束
DROP INDEX uk_merchant_period ON merchant_sales_report;

-- 3. 新增字典
INSERT INTO sys_dict_type (dict_name, dict_type, status) VALUES ('销售类型', 'sales_type', 1);
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, dict_sort, status) VALUES
('sales_type', '堂食', 'DINE_IN', 1, 1),
('sales_type', '外卖', 'TAKEOUT', 2, 1),
('sales_type', '团购', 'GROUP_BUY', 3, 1),
('sales_type', '配送', 'DELIVERY', 4, 1),
('sales_type', '线上电商', 'ONLINE', 5, 1),
('sales_type', '线下门店', 'OFFLINE', 6, 1),
('sales_type', '其他', 'OTHER', 7, 1);
```

### 3.2 后端变更

| 层级 | 文件 | 变更 |
|------|------|------|
| Entity | `MerchantSalesItem.java` | 加 `salesType` 字段 |
| DTO | `SalesItemDTO.java` | 加 `salesType` 字段 |
| Service | `SalesReportServiceImpl.java` | 简易模式按行生成 item；移除按日重复校验 |
| Mapper XML | `MerchantSalesReportMapper.xml` | 查询结果增加 sales_type 映射 |

### 3.3 前端变更

| 文件 | 变更 |
|------|------|
| `frontend/src/views/operation/sales/index.vue` | 简易模式按行录入 + 详细模式加 sales_type 列 |
| `miniprogram/src/pagesOperation/sales/form.vue` | 按行录入 + 补终端号/支付/小票上传 |

## 4. 技术约束

- Java 8 兼容：不使用 var、List.of()、switch 表达式等 Java 9+ 特性
- 前端 Lucide Icons，不使用 Element Plus Icons
- 小程序 SCSS 变量使用 `$brand-primary`、`$border-color`
- 图片上传走 `/api/file/upload`，需带 Authorization header

## 5. 集成方案

- 不新增模块，在现有 `operation/sales` 模块内扩展
- 不引入新依赖
- 与现有审批流程、通知系统、月度费用计算无缝衔接
- 销售类型字典通过已有的 `sys_dict` 体系管理
