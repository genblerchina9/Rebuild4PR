# TASK - 营运管理工作台 任务拆分

## 任务依赖图

```mermaid
graph TD
    T1[T1: 数据库变更<br/>merchant_renovation改造 + merchant_sales_report新建]
    T2[T2: 后端-开业筹备改造<br/>Entity/Mapper/Service/Controller]
    T3[T3: 后端-销售上报审核<br/>Entity/Mapper/Service/Controller]
    T4[T4: 前端-开业筹备工作台改造<br/>页面UI+API+i18n]
    T5[T5: 前端-销售上报页面<br/>页面+API+i18n]
    T6[T6: 前端-销售审核页面<br/>页面+API+i18n]
    T7[T7: 菜单与权限配置<br/>数据库菜单SQL]
    T8[T8: 集成测试与验收]

    T1 --> T2
    T1 --> T3
    T2 --> T4
    T3 --> T5
    T3 --> T6
    T2 --> T7
    T3 --> T7
    T4 --> T8
    T5 --> T8
    T6 --> T8
    T7 --> T8
```

---

## T1: 数据库变更

**输入依赖**：DESIGN文档
**输出**：SQL脚本 + 执行

### 内容
1. `merchant_renovation` 表新增字段：
   - `renovation_manager` VARCHAR(64) 装修负责人
   - `renovation_manager_phone` VARCHAR(32) 负责人电话
   - `renovation_company` VARCHAR(128) 装修公司名称
   - `opening_date` DATE 实际开业日期
   - `opening_by` VARCHAR(64) 开业确认人
   - `reject_reason` TEXT 验收驳回原因
2. 数据迁移：将现有status值映射为新值
   - APPLIED → PENDING_ENTRY
   - PERMITTED → RENOVATING
   - IN_PROGRESS → RENOVATING
   - COMPLETED → PENDING_OPENING
   - ACCEPTED → PENDING_OPENING
   - REJECTED → RENOVATING
3. 新建 `merchant_sales_report` 表

### 验收标准
- SQL脚本可重复执行（IF NOT EXISTS / IF EXISTS检查）
- 现有数据迁移正确
- 新表创建成功，唯一约束生效

---

## T2: 后端 - 开业筹备改造

**输入依赖**：T1
**输出**：改造后的后端代码

### 内容
1. **Entity**：`MerchantRenovation.java` 新增字段
2. **Mapper XML**：更新查询SQL，新增字段映射
3. **Service**：
   - 重写状态机：PENDING_ENTRY → RENOVATING → PENDING_OPENING → OPENED
   - 新增 `approveEntry()` 核准进场方法
   - 新增 `completeAndAccept()` 完工验收方法（合并原complete+accept）
   - 新增 `confirmOpening()` 确认开业方法
   - 确认开业时联动：更新 merchant_contract.opening_date + asset_shop.status
   - 重写 `getStatistics()` 适配新状态
4. **Controller**：
   - 新增 `PUT /{id}/entry` 核准进场
   - 新增 `PUT /{id}/complete-accept` 完工验收
   - 新增 `PUT /{id}/confirm-opening` 确认开业
   - 废弃原 permit/start/complete/accept 四个接口
   - 更新create逻辑（默认status改为PENDING_ENTRY）

### 验收标准
- 4步状态流转正确，不可跳步
- 验收驳回后回到RENOVATING状态
- 确认开业后，对应合同的opening_date被更新
- 确认开业后，对应铺位的status被更新
- 编译通过，无报错

---

## T3: 后端 - 销售上报与审核

**输入依赖**：T1
**输出**：全新后端代码

### 内容
1. **Entity**：`MerchantSalesReport.java`
2. **Mapper**：`MerchantSalesReportMapper.java` + XML
   - 分页查询（关联商户、铺位、合同信息）
   - 按状态统计
   - 检查重复（同一商户同一月份）
3. **Service**：`ISalesReportService.java` + `SalesReportServiceImpl.java`
   - `submitReport()` 提交上报（校验唯一性）
   - `updateReport()` 修改（仅PENDING）
   - `withdrawReport()` 撤回（仅PENDING）
   - `approveReport()` 审核通过
   - `rejectReport()` 审核驳回
   - `batchApprove()` 批量通过
   - `exportData()` 导出Excel（使用EasyExcel或POI）
   - `getStatistics()` 统计概览
4. **Controller**：`SalesReportController.java`
   - 完整REST接口，按DESIGN文档定义
   - 权限注解

### 验收标准
- CRUD接口正常工作
- 同一商户同一月份不可重复提交（已通过状态下）
- 驳回后可重新提交
- 批量通过正确处理
- 导出Excel可下载
- 编译通过

---

## T4: 前端 - 开业筹备工作台改造

**输入依赖**：T2
**输出**：改造后的前端页面

### 内容
1. **API层**：`renovation.js` 更新接口定义
   - 替换 permit/start/complete/accept → entry/complete-accept/confirm-opening
2. **i18n**：`operation.js` 更新中英文key
   - 状态名称：待进场/装修中/待开业/已开业
   - 新增字段label：装修负责人、装修公司、开业日期等
   - 弹窗标题、确认提示等
3. **页面改造**：`renovation/index.vue`
   - 统计卡片改为4个：待进场/装修中/待开业/已开业
   - 表格增加"装修负责人"列
   - 状态选项改为4个
   - 操作按钮逻辑适配新状态：
     - PENDING_ENTRY → 编辑、核准进场、删除
     - RENOVATING → 完工验收
     - PENDING_OPENING → 确认开业
     - OPENED → 仅查看
   - 详情弹窗时间线改为4步
4. **新增弹窗**：
   - 核准进场弹窗（填写装修负责人、电话、预计周期）
   - 确认开业弹窗（填写实际开业日期）
   - 完工验收弹窗（改造原验收弹窗，增加装修公司字段）

### 验收标准
- 页面正常展示，4个统计卡片数据正确
- 各状态下操作按钮正确显示
- 核准进场→装修中流程正常
- 完工验收通过/驳回流程正常
- 确认开业流程正常
- 详情时间线4步正确展示
- 中英文切换正常

---

## T5: 前端 - 销售上报页面

**输入依赖**：T3
**输出**：新建页面

### 内容
1. **API层**：新建 `salesReport.js`
2. **i18n**：在 `operation.js` 新增 `salesReport` 命名空间
3. **页面**：新建 `operation/sales-report/index.vue`
   - 统计卡片
   - 搜索栏（商户名称、上报月份、状态）
   - 数据表格（el-table）
   - 代报上报弹窗
   - 编辑弹窗（复用上报弹窗）
   - 详情弹窗
   - 撤回确认

### 验收标准
- 页面正常展示
- 代报上报流程完整（选商户→填月份金额→提交）
- 商户选择后自动带出铺位
- 编辑功能正常（仅PENDING状态可编辑）
- 撤回功能正常
- 中英文切换正常

---

## T6: 前端 - 销售审核页面

**输入依赖**：T3
**输出**：新建页面

### 内容
1. **页面**：新建 `operation/sales-audit/index.vue`
   - 搜索栏（商户名称、上报月份、状态）
   - 数据表格（el-table，支持多选）
   - 批量通过按钮
   - 单条通过/驳回操作
   - 驳回弹窗（必填原因）
   - 导出Excel按钮（调用后端导出接口）

### 验收标准
- 页面正常展示
- 单条审核通过/驳回流程正常
- 批量通过功能正常
- 驳回时必须填写原因
- 导出Excel可下载
- 中英文切换正常

---

## T7: 菜单与权限配置

**输入依赖**：T2, T3
**输出**：SQL脚本

### 内容
1. 更新菜单名称：装修管理 → 开业筹备
2. 新增菜单：销售上报（/operation/sales-report）
3. 新增菜单：销售审核（/operation/sales-audit）
4. 新增权限按钮：operation:sales:list/query/add/edit/audit/export
5. 更新原装修管理权限按钮名称（如需要）

### 验收标准
- 菜单正确显示
- 权限控制生效
- 无权限用户无法访问对应页面和操作

---

## T8: 集成测试与验收

**输入依赖**：T4, T5, T6, T7
**输出**：ACCEPTANCE文档

### 内容
1. 开业筹备全流程测试：创建→核准进场→完工验收→确认开业
2. 验收驳回→重新装修→再次验收测试
3. 开业联动验证：合同opening_date回写、铺位状态更新
4. 销售上报全流程测试：代报→修改→撤回→重新提交
5. 销售审核全流程测试：通过/驳回/批量通过
6. 驳回后重新提交测试
7. 数据查询+导出测试
8. 权限控制测试
9. 中英文切换测试

---

## 执行顺序建议

```
阶段一（并行）：T1 数据库变更
阶段二（并行）：T2 后端-开业筹备 + T3 后端-销售上报
阶段三（并行）：T4 前端-开业筹备 + T5 前端-销售上报 + T6 前端-销售审核 + T7 菜单权限
阶段四：T8 集成测试
```
