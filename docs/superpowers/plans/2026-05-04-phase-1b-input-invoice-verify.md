# Phase 1-B: 进项发票录入核验 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现联营进项发票的录入、核验（自动匹配应付账单金额）、差异处理功能

**Architecture:** 新建 `input_invoice` 表独立管理进项发票（与现有输出发票平台系统解耦）。核验逻辑通过 `partner_id` 匹配 `bill(direction=PAYABLE)` 自动对比金额，匹配则通过，不匹配则进入差异处理。通知模板复用 `sys_notification_template`。

**Tech Stack:** Spring Boot 2.x / MyBatis-Plus / Java 8 / MySQL

---

## File Structure

| File | Responsibility |
|------|---------------|
| `database/sql/163_input_invoice_table.sql` | 进项发票表 DDL |
| `database/sql/164_input_invoice_menu_buttons.sql` | 进项发票核验 F型按钮权限 |
| `database/sql/165_input_invoice_notification_templates.sql` | 通知模板 |
| `backend/src/main/java/com/mallmanagesystem/entity/InputInvoice.java` | 进项发票实体 |
| `backend/src/main/java/com/mallmanagesystem/mapper/InputInvoiceMapper.java` | Mapper |
| `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceCreateDTO.java` | 录入 DTO |
| `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceQueryDTO.java` | 查询 DTO |
| `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceDiscrepancyDTO.java` | 差异处理 DTO |
| `backend/src/main/java/com/mallmanagesystem/vo/InputInvoiceVO.java` | 列表/详情 VO |
| `backend/src/main/java/com/mallmanagesystem/vo/InvoiceVerifyResultVO.java` | 核验结果 VO |
| `backend/src/main/java/com/mallmanagesystem/service/IInputInvoiceService.java` | Service 接口 |
| `backend/src/main/java/com/mallmanagesystem/service/impl/InputInvoiceServiceImpl.java` | Service 实现 |
| `backend/src/main/java/com/mallmanagesystem/controller/InputInvoiceController.java` | REST 控制器 |
| `backend/src/test/java/com/mallmanagesystem/invoice/InputInvoiceServiceTest.java` | 单元测试 |

---

## Existing Code References

| 类 | 路径 | 用途 |
|---|------|------|
| `Bill` | `com.mallmanagesystem.entity.Bill` | direction/billSource/partnerId/deptId/grossAmount/netAmount/taxAmount/paidAmount/status/contractId |
| `BillMapper` | `com.mallmanagesystem.mapper.BillMapper` | 查询应付账单用 |
| `PaymentWriteOffController` | `com.mallmanagesystem.controller.PaymentWriteOffController` | Controller 注解模式参考 |
| `PaymentWriteOffServiceImpl` | `com.mallmanagesystem.service.impl.PaymentWriteOffServiceImpl` | Service 模式参考（LambdaQueryWrapper/LambdaUpdateWrapper/PageResult/Result） |
| `NotificationHelper` | `com.mallmanagesystem.notification.NotificationHelper` | notify(templateKey, bizId, bizNo, creatorUsername) |
| `SecurityUtils` | `com.mallmanagesystem.util.SecurityUtils` | getCurrentUsername() |
| `Result<T>` | `com.mallmanagesystem.common.Result` | Result.success(data) / Result.error(msg) |
| `PageResult<T>` | `com.mallmanagesystem.common.PageResult` | PageResult.of(records, total, size, current) |
| `Log` | `com.mallmanagesystem.annotation.Log` | @Log(module, function, description, businessType, operationType) |

**关键约束**：
- Java 8：禁止 `List.of()`、`Map.of()`、`var`、records、text blocks、switch expressions
- 物理删除：不使用 `@TableLogic` + `deleted` 字段
- sys_menu：visible=1 显示，status=1 启用，C=菜单，F=按钮
- 进项发票核验 C型菜单 id=2047650000000000001，parent=2047648090740469763（联营管理），perms=`joint:invoice:verify:list`

---

### Task 1: DDL — input_invoice 表

**Files:**
- Create: `database/sql/163_input_invoice_table.sql`

- [ ] **Step 1: Write the DDL**

```sql
-- =============================================================
-- Phase 1-B · Task 1
-- 进项发票表
-- =============================================================

CREATE TABLE IF NOT EXISTS input_invoice (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    invoice_no VARCHAR(50) NOT NULL COMMENT '发票号码',
    invoice_code VARCHAR(50) DEFAULT NULL COMMENT '发票代码',

    -- 发票类别
    invoice_category VARCHAR(20) NOT NULL DEFAULT 'SPECIAL' COMMENT '发票类别：ORDINARY-普票/SPECIAL-专票',

    -- 开票方信息
    partner_id BIGINT NOT NULL COMMENT '开票方ID（商户/供应商 merchant_info.id）',
    seller_name VARCHAR(100) DEFAULT NULL COMMENT '开票方名称',
    seller_tax_no VARCHAR(30) DEFAULT NULL COMMENT '开票方税号',

    -- 金额信息（含税/去税四字段）
    gross_amount DECIMAL(12,2) NOT NULL COMMENT '价税合计（含税额）',
    tax_rate DECIMAL(5,4) NOT NULL COMMENT '税率',
    tax_amount DECIMAL(12,2) NOT NULL COMMENT '税额',
    net_amount DECIMAL(12,2) NOT NULL COMMENT '不含税金额（去税额）',

    -- 关联业务
    business_mode VARCHAR(20) NOT NULL DEFAULT 'JOINT' COMMENT '业务模式：JOINT-联营',
    dept_id BIGINT DEFAULT NULL COMMENT '业务管理部门ID',
    contract_id BIGINT DEFAULT NULL COMMENT '关联合同ID',
    bill_id BIGINT DEFAULT NULL COMMENT '关联应付账单ID',

    -- 发票日期
    invoice_date DATE NOT NULL COMMENT '开票日期',

    -- 核验信息
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT-待核验/VERIFIED-已核验/DISCREPANCY-差异',
    verify_result VARCHAR(20) DEFAULT NULL COMMENT '核验结果：MATCH-匹配/MISMATCH-不匹配',
    verify_comment VARCHAR(500) DEFAULT NULL COMMENT '核验备注',
    verified_by VARCHAR(64) DEFAULT NULL COMMENT '核验人',
    verified_time DATETIME DEFAULT NULL COMMENT '核验时间',

    -- 发票影像
    image_url VARCHAR(500) DEFAULT NULL COMMENT '发票影像URL',

    -- 备注
    remark VARCHAR(500) DEFAULT NULL COMMENT '备注',

    -- 系统字段
    create_by VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT NULL COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    PRIMARY KEY (id),
    INDEX idx_partner (partner_id),
    INDEX idx_status (status),
    INDEX idx_bill (bill_id),
    INDEX idx_date (invoice_date),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='进项发票';
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/163_input_invoice_table.sql`
Expected: Table created successfully

- [ ] **Step 3: Commit**

```bash
git add database/sql/163_input_invoice_table.sql
git commit -m "feat(invoice): add input_invoice table DDL (Phase 1-B Task 1)"
```

---

### Task 2: DDL — 进项发票核验按钮权限

**Files:**
- Create: `database/sql/164_input_invoice_menu_buttons.sql`

**Context:** 进项发票核验 C型菜单 id=2047650000000000001（Phase 1-A 已创建），需要在其下创建 F型操作按钮。

- [ ] **Step 1: Write the DDL**

```sql
-- =============================================================
-- Phase 1-B · Task 2
-- 进项发票核验 F型按钮权限
-- 父菜单: 进项发票核验 id=2047650000000000001
-- =============================================================

-- 发票录入
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000021, '发票录入', 2047650000000000001, 1, '', '', 'F', 1, 1, 'joint:invoice:verify:create', NULL, 0, NOW());

-- 发票核验
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000022, '发票核验', 2047650000000000001, 2, '', '', 'F', 1, 1, 'joint:invoice:verify:check', NULL, 0, NOW());

-- 差异处理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000023, '差异处理', 2047650000000000001, 3, '', '', 'F', 1, 1, 'joint:invoice:verify:discrepancy', NULL, 0, NOW());

-- 导出
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000024, '导出', 2047650000000000001, 4, '', '', 'F', 1, 1, 'joint:invoice:verify:export', NULL, 0, NOW());
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/164_input_invoice_menu_buttons.sql`
Expected: 4 rows inserted

- [ ] **Step 3: Commit**

```bash
git add database/sql/164_input_invoice_menu_buttons.sql
git commit -m "feat(menu): add input invoice button permissions (Phase 1-B Task 2)"
```

---

### Task 3: DDL — 进项发票通知模板

**Files:**
- Create: `database/sql/165_input_invoice_notification_templates.sql`

- [ ] **Step 1: Write the DDL**

```sql
-- =============================================================
-- Phase 1-B · Task 3
-- 进项发票通知模板
-- =============================================================

-- 发票核验通过
INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('INVOICE_INPUT_VERIFIED', '进项发票核验通过', 'BUSINESS',
   '进项发票核验通过 - {bizNo}',
   '发票 {bizNo} 已通过核验，金额与应付账单匹配',
   '/joint/invoice/verify',
   'finance_manager', 0, 'NORMAL', 'INVOICE', 'IN_APP', 1);

-- 发票核验差异
INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('INVOICE_INPUT_DISCREPANCY', '进项发票核验差异', 'BUSINESS',
   '进项发票差异提醒 - {bizNo}',
   '发票 {bizNo} 核验发现金额差异，请及时处理',
   '/joint/invoice/verify',
   'finance_manager', 1, 'HIGH', 'INVOICE', 'IN_APP', 1);
```

- [ ] **Step 2: Execute DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/165_input_invoice_notification_templates.sql`
Expected: 2 rows inserted

- [ ] **Step 3: Commit**

```bash
git add database/sql/165_input_invoice_notification_templates.sql
git commit -m "feat(notification): add input invoice notification templates (Phase 1-B Task 3)"
```

---

### Task 4: Entity + Mapper

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/InputInvoice.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/InputInvoiceMapper.java`

**Context:** Follow entity patterns from `Bill.java`. Use `@TableName`, `@TableId(type = IdType.AUTO)`, `@TableField`. No soft delete — 物理删除。

- [ ] **Step 1: Create InputInvoice entity**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("input_invoice")
public class InputInvoice {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("invoice_no")
    private String invoiceNo;

    @TableField("invoice_code")
    private String invoiceCode;

    /** 发票类别：ORDINARY-普票/SPECIAL-专票 */
    @TableField("invoice_category")
    private String invoiceCategory;

    /** 开票方ID（商户/供应商 merchant_info.id） */
    @TableField("partner_id")
    private Long partnerId;

    @TableField("seller_name")
    private String sellerName;

    @TableField("seller_tax_no")
    private String sellerTaxNo;

    /** 价税合计（含税额） */
    @TableField("gross_amount")
    private BigDecimal grossAmount;

    /** 税率 */
    @TableField("tax_rate")
    private BigDecimal taxRate;

    /** 税额 */
    @TableField("tax_amount")
    private BigDecimal taxAmount;

    /** 不含税金额（去税额） */
    @TableField("net_amount")
    private BigDecimal netAmount;

    /** 业务模式：JOINT-联营 */
    @TableField("business_mode")
    private String businessMode;

    @TableField("dept_id")
    private Long deptId;

    @TableField("contract_id")
    private Long contractId;

    /** 关联应付账单ID */
    @TableField("bill_id")
    private Long billId;

    @TableField("invoice_date")
    private LocalDate invoiceDate;

    /** 状态：DRAFT-待核验/VERIFIED-已核验/DISCREPANCY-差异 */
    @TableField("status")
    private String status;

    /** 核验结果：MATCH-匹配/MISMATCH-不匹配 */
    @TableField("verify_result")
    private String verifyResult;

    @TableField("verify_comment")
    private String verifyComment;

    @TableField("verified_by")
    private String verifiedBy;

    @TableField("verified_time")
    private LocalDateTime verifiedTime;

    @TableField("image_url")
    private String imageUrl;

    @TableField("remark")
    private String remark;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
```

- [ ] **Step 2: Create InputInvoiceMapper**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.InputInvoice;

public interface InputInvoiceMapper extends BaseMapper<InputInvoice> {
}
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/InputInvoice.java backend/src/main/java/com/mallmanagesystem/mapper/InputInvoiceMapper.java
git commit -m "feat(invoice): add InputInvoice entity and mapper (Phase 1-B Task 4)"
```

---

### Task 5: DTO/VO

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceCreateDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceQueryDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceDiscrepancyDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/InputInvoiceVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/InvoiceVerifyResultVO.java`

- [ ] **Step 1: Create InputInvoiceCreateDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InputInvoiceCreateDTO {

    private String invoiceNo;

    private String invoiceCode;

    /** ORDINARY-普票/SPECIAL-专票 */
    private String invoiceCategory;

    /** 开票方ID */
    private Long partnerId;

    private String sellerName;

    private String sellerTaxNo;

    /** 价税合计 */
    private BigDecimal grossAmount;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private BigDecimal netAmount;

    private Long deptId;

    private Long contractId;

    /** 关联应付账单ID（可选，核验时自动匹配） */
    private Long billId;

    /** 开票日期，格式 yyyy-MM-dd */
    private String invoiceDate;

    /** 发票影像URL */
    private String imageUrl;

    private String remark;
}
```

- [ ] **Step 2: Create InputInvoiceQueryDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class InputInvoiceQueryDTO {

    private Integer pageNum = 1;

    private Integer pageSize = 10;

    /** 状态筛选：DRAFT/VERIFIED/DISCREPANCY */
    private String status;

    /** 开票方ID */
    private Long partnerId;

    /** 关键词搜索（发票号码/开票方名称） */
    private String keyword;

    /** 开票日期起，格式 yyyy-MM-dd */
    private String startDate;

    /** 开票日期止，格式 yyyy-MM-dd */
    private String endDate;
}
```

- [ ] **Step 3: Create InputInvoiceDiscrepancyDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

@Data
public class InputInvoiceDiscrepancyDTO {

    /** 处理动作：FORCE_VERIFY-强制通过 / REJECT-退回 */
    private String action;

    /** 处理备注 */
    private String comment;

    /** 重新关联的账单ID（可选） */
    private Long billId;
}
```

- [ ] **Step 4: Create InputInvoiceVO**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InputInvoiceVO {

    private Long id;

    private String invoiceNo;

    private String invoiceCode;

    private String invoiceCategory;

    private Long partnerId;

    private String sellerName;

    private String sellerTaxNo;

    private BigDecimal grossAmount;

    private BigDecimal taxRate;

    private BigDecimal taxAmount;

    private BigDecimal netAmount;

    private String businessMode;

    private Long deptId;

    private Long contractId;

    private Long billId;

    private String invoiceDate;

    private String status;

    private String verifyResult;

    private String verifyComment;

    private String verifiedBy;

    private String verifiedTime;

    private String imageUrl;

    private String remark;

    private String createBy;

    private String createTime;

    /** 关联账单的含税金额（核验对比用） */
    private BigDecimal billGrossAmount;

    /** 差额 = 发票含税金额 - 账单含税金额 */
    private BigDecimal differenceAmount;
}
```

- [ ] **Step 5: Create InvoiceVerifyResultVO**

```java
package com.mallmanagesystem.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvoiceVerifyResultVO {

    private Long invoiceId;

    /** MATCH-匹配/MISMATCH-不匹配 */
    private String verifyResult;

    /** 发票金额 */
    private BigDecimal invoiceAmount;

    /** 账单金额 */
    private BigDecimal billAmount;

    /** 差额 */
    private BigDecimal difference;

    /** 匹配的账单ID */
    private Long matchedBillId;

    /** 说明 */
    private String message;
}
```

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceCreateDTO.java backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceQueryDTO.java backend/src/main/java/com/mallmanagesystem/dto/InputInvoiceDiscrepancyDTO.java backend/src/main/java/com/mallmanagesystem/vo/InputInvoiceVO.java backend/src/main/java/com/mallmanagesystem/vo/InvoiceVerifyResultVO.java
git commit -m "feat(invoice): add input invoice DTOs and VOs (Phase 1-B Task 5)"
```

---

### Task 6: Service — IInputInvoiceService + InputInvoiceServiceImpl

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IInputInvoiceService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/InputInvoiceServiceImpl.java`

**Context:**
- `BillMapper` at `com.mallmanagesystem.mapper.BillMapper` — 查询 `Bill` 实体
- `Bill` 实体字段：direction, billSource, partnerId, deptId, grossAmount, netAmount, taxAmount, paidAmount, status, contractId
- `NotificationHelper` at `com.mallmanagesystem.notification.NotificationHelper` — notify(templateKey, bizId, bizNo, creatorUsername)
- `SecurityUtils` at `com.mallmanagesystem.util.SecurityUtils` — getCurrentUsername()
- Follow `PaymentWriteOffServiceImpl` patterns exactly (LambdaQueryWrapper, LambdaUpdateWrapper, Result, PageResult)
- **Java 8** — use `new ArrayList<>()`, `Collections.emptyList()`, not `List.of()`

**核验逻辑：**
1. 获取发票，状态必须为 DRAFT 或 DISCREPANCY
2. 如果发票已关联 bill_id → 直接取该 bill
3. 否则自动查找：Bill where direction='PAYABLE' AND partner_id=invoice.partnerId AND status IN ('CONFIRMED','PARTIAL') ORDER BY create_time DESC LIMIT 1
4. 对比 grossAmount → 匹配则 VERIFIED，不匹配则 DISCREPANCY
5. 发送对应通知

**差异处理逻辑：**
- `FORCE_VERIFY`：强制标记为 VERIFIED，填写 comment
- `REJECT`：标记为 DISCREPANCY 并等待重新录入

- [ ] **Step 1: Create IInputInvoiceService interface**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;

import java.util.List;

public interface IInputInvoiceService {

    Result<Long> create(InputInvoiceCreateDTO dto);

    Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto);

    Result<InputInvoiceVO> detail(Long id);

    Result<InvoiceVerifyResultVO> verify(Long id);

    Result<Void> handleDiscrepancy(Long id, InputInvoiceDiscrepancyDTO dto);

    Result<Void> delete(Long id);

    Result<List<InputInvoiceVO>> getAvailableBills(Long partnerId);
}
```

- [ ] **Step 2: Create InputInvoiceServiceImpl**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.InputInvoice;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.InputInvoiceMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IInputInvoiceService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InputInvoiceServiceImpl implements IInputInvoiceService {

    private final InputInvoiceMapper inputInvoiceMapper;
    private final BillMapper billMapper;
    private final NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(InputInvoiceCreateDTO dto) {
        // 校验发票号唯一
        LambdaQueryWrapper<InputInvoice> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(InputInvoice::getInvoiceNo, dto.getInvoiceNo());
        if (inputInvoiceMapper.selectCount(existWrapper) > 0) {
            return Result.error("发票号码已存在：" + dto.getInvoiceNo());
        }

        InputInvoice invoice = new InputInvoice();
        invoice.setInvoiceNo(dto.getInvoiceNo());
        invoice.setInvoiceCode(dto.getInvoiceCode());
        invoice.setInvoiceCategory(dto.getInvoiceCategory() != null ? dto.getInvoiceCategory() : "SPECIAL");
        invoice.setPartnerId(dto.getPartnerId());
        invoice.setSellerName(dto.getSellerName());
        invoice.setSellerTaxNo(dto.getSellerTaxNo());
        invoice.setGrossAmount(dto.getGrossAmount());
        invoice.setTaxRate(dto.getTaxRate());
        invoice.setTaxAmount(dto.getTaxAmount());
        invoice.setNetAmount(dto.getNetAmount());
        invoice.setBusinessMode("JOINT");
        invoice.setDeptId(dto.getDeptId());
        invoice.setContractId(dto.getContractId());
        invoice.setBillId(dto.getBillId());
        invoice.setInvoiceDate(dto.getInvoiceDate() != null ? LocalDate.parse(dto.getInvoiceDate()) : LocalDate.now());
        invoice.setImageUrl(dto.getImageUrl());
        invoice.setRemark(dto.getRemark());
        invoice.setStatus("DRAFT");
        invoice.setCreateBy(SecurityUtils.getCurrentUsername());

        inputInvoiceMapper.insert(invoice);
        log.info("进项发票已录入，id={}, invoiceNo={}", invoice.getId(), invoice.getInvoiceNo());
        return Result.success(invoice.getId());
    }

    @Override
    public Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto) {
        LambdaQueryWrapper<InputInvoice> wrapper = new LambdaQueryWrapper<>();
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(InputInvoice::getStatus, dto.getStatus());
        }
        if (dto.getPartnerId() != null) {
            wrapper.eq(InputInvoice::getPartnerId, dto.getPartnerId());
        }
        if (dto.getKeyword() != null && !dto.getKeyword().isEmpty()) {
            wrapper.and(w -> w.like(InputInvoice::getInvoiceNo, dto.getKeyword())
                    .or().like(InputInvoice::getSellerName, dto.getKeyword()));
        }
        if (dto.getStartDate() != null && !dto.getStartDate().isEmpty()) {
            wrapper.ge(InputInvoice::getInvoiceDate, LocalDate.parse(dto.getStartDate()));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().isEmpty()) {
            wrapper.le(InputInvoice::getInvoiceDate, LocalDate.parse(dto.getEndDate()));
        }
        wrapper.orderByDesc(InputInvoice::getCreateTime);

        Page<InputInvoice> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        Page<InputInvoice> result = inputInvoiceMapper.selectPage(page, wrapper);

        List<InputInvoiceVO> voList = new ArrayList<InputInvoiceVO>();
        for (InputInvoice invoice : result.getRecords()) {
            voList.add(convertToVO(invoice));
        }

        return Result.success(PageResult.of(voList, result.getTotal(), result.getSize(), result.getCurrent()));
    }

    @Override
    public Result<InputInvoiceVO> detail(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        return Result.success(convertToVO(invoice));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<InvoiceVerifyResultVO> verify(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if (!"DRAFT".equals(invoice.getStatus()) && !"DISCREPANCY".equals(invoice.getStatus())) {
            return Result.error("仅待核验或差异状态的发票可执行核验");
        }

        Bill matchedBill = null;

        // 优先使用已关联的 bill_id
        if (invoice.getBillId() != null) {
            matchedBill = billMapper.selectById(invoice.getBillId());
            if (matchedBill != null && !"PAYABLE".equals(matchedBill.getDirection())) {
                matchedBill = null;
            }
        }

        // 自动匹配：查找该商户最近的应付账单
        if (matchedBill == null) {
            LambdaQueryWrapper<Bill> billWrapper = new LambdaQueryWrapper<>();
            billWrapper.eq(Bill::getDeleted, 0)
                    .eq(Bill::getDirection, "PAYABLE")
                    .eq(Bill::getPartnerId, invoice.getPartnerId())
                    .in(Bill::getStatus, Arrays.asList("CONFIRMED", "PARTIAL"))
                    .orderByDesc(Bill::getCreateTime)
                    .last("LIMIT 1");
            matchedBill = billMapper.selectOne(billWrapper);
        }

        InvoiceVerifyResultVO vo = new InvoiceVerifyResultVO();
        vo.setInvoiceId(id);
        vo.setInvoiceAmount(invoice.getGrossAmount());

        if (matchedBill == null) {
            // 无匹配账单
            updateVerifyStatus(id, "DISCREPANCY", "MISMATCH", "未找到匹配的应付账单", null);
            vo.setVerifyResult("MISMATCH");
            vo.setMessage("未找到匹配的应付账单");
            sendDiscrepancyNotification(invoice);
            return Result.success(vo);
        }

        vo.setBillAmount(matchedBill.getGrossAmount());
        vo.setMatchedBillId(matchedBill.getId());
        vo.setDifference(invoice.getGrossAmount().subtract(matchedBill.getGrossAmount()));

        if (invoice.getGrossAmount().compareTo(matchedBill.getGrossAmount()) == 0) {
            // 金额匹配
            updateVerifyStatus(id, "VERIFIED", "MATCH", "金额匹配", matchedBill.getId());
            vo.setVerifyResult("MATCH");
            vo.setMessage("核验通过，金额匹配");
            sendVerifiedNotification(invoice);
        } else {
            // 金额差异
            updateVerifyStatus(id, "DISCREPANCY", "MISMATCH",
                    "金额差异：发票" + invoice.getGrossAmount() + " vs 账单" + matchedBill.getGrossAmount(),
                    matchedBill.getId());
            vo.setVerifyResult("MISMATCH");
            vo.setMessage("金额不匹配，差额：" + vo.getDifference());
            sendDiscrepancyNotification(invoice);
        }

        log.info("进项发票核验完成，id={}, result={}", id, vo.getVerifyResult());
        return Result.success(vo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> handleDiscrepancy(Long id, InputInvoiceDiscrepancyDTO dto) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if (!"DISCREPANCY".equals(invoice.getStatus())) {
            return Result.error("仅差异状态的可执行差异处理");
        }

        String username = SecurityUtils.getCurrentUsername();
        LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(InputInvoice::getId, id)
                .set(InputInvoice::getVerifiedBy, username)
                .set(InputInvoice::getVerifiedTime, LocalDateTime.now());

        if ("FORCE_VERIFY".equals(dto.getAction())) {
            wrapper.set(InputInvoice::getStatus, "VERIFIED")
                    .set(InputInvoice::getVerifyResult, "MATCH")
                    .set(InputInvoice::getVerifyComment, dto.getComment() != null ? dto.getComment() : "人工强制通过");
            if (dto.getBillId() != null) {
                wrapper.set(InputInvoice::getBillId, dto.getBillId());
            }
            log.info("进项发票差异处理-强制通过，id={}", id);
            sendVerifiedNotification(invoice);
        } else if ("REJECT".equals(dto.getAction())) {
            wrapper.set(InputInvoice::getStatus, "DRAFT")
                    .set(InputInvoice::getVerifyResult, null)
                    .set(InputInvoice::getVerifyComment, dto.getComment() != null ? dto.getComment() : "退回重新录入");
            log.info("进项发票差异处理-退回，id={}", id);
        } else {
            return Result.error("不支持的操作类型：" + dto.getAction());
        }

        inputInvoiceMapper.update(null, wrapper);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        InputInvoice invoice = inputInvoiceMapper.selectById(id);
        if (invoice == null) {
            return Result.error("发票不存在");
        }
        if (!"DRAFT".equals(invoice.getStatus())) {
            return Result.error("仅待核验状态的发票可删除");
        }
        inputInvoiceMapper.deleteById(id);
        log.info("进项发票已删除，id={}", id);
        return Result.success();
    }

    @Override
    public Result<List<InputInvoiceVO>> getAvailableBills(Long partnerId) {
        LambdaQueryWrapper<Bill> billWrapper = new LambdaQueryWrapper<>();
        billWrapper.eq(Bill::getDeleted, 0)
                .eq(Bill::getDirection, "PAYABLE")
                .eq(Bill::getPartnerId, partnerId)
                .in(Bill::getStatus, Arrays.asList("CONFIRMED", "PARTIAL"))
                .orderByDesc(Bill::getCreateTime);

        List<Bill> bills = billMapper.selectList(billWrapper);
        List<InputInvoiceVO> voList = new ArrayList<InputInvoiceVO>();
        for (Bill bill : bills) {
            InputInvoiceVO vo = new InputInvoiceVO();
            vo.setBillId(bill.getId());
            vo.setBillGrossAmount(bill.getGrossAmount());
            vo.setPartnerId(bill.getPartnerId());
            vo.setContractId(bill.getContractId());
            vo.setDeptId(bill.getDeptId());
            if (bill.getBillDate() != null) {
                vo.setInvoiceDate(bill.getBillDate().toString());
            }
            vo.setRemark(bill.getFeeItemName());
            voList.add(vo);
        }
        return Result.success(voList);
    }

    private void updateVerifyStatus(Long invoiceId, String status, String verifyResult,
                                     String comment, Long billId) {
        LambdaUpdateWrapper<InputInvoice> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(InputInvoice::getId, invoiceId)
                .set(InputInvoice::getStatus, status)
                .set(InputInvoice::getVerifyResult, verifyResult)
                .set(InputInvoice::getVerifyComment, comment)
                .set(InputInvoice::getVerifiedBy, SecurityUtils.getCurrentUsername())
                .set(InputInvoice::getVerifiedTime, LocalDateTime.now());
        if (billId != null) {
            wrapper.set(InputInvoice::getBillId, billId);
        }
        inputInvoiceMapper.update(null, wrapper);
    }

    private void sendVerifiedNotification(InputInvoice invoice) {
        try {
            notificationHelper.notify("INVOICE_INPUT_VERIFIED",
                    invoice.getId(), invoice.getInvoiceNo(), invoice.getCreateBy());
        } catch (Exception e) {
            log.warn("进项发票核验通过通知发送失败：{}", e.getMessage());
        }
    }

    private void sendDiscrepancyNotification(InputInvoice invoice) {
        try {
            notificationHelper.notify("INVOICE_INPUT_DISCREPANCY",
                    invoice.getId(), invoice.getInvoiceNo(), invoice.getCreateBy());
        } catch (Exception e) {
            log.warn("进项发票差异通知发送失败：{}", e.getMessage());
        }
    }

    private InputInvoiceVO convertToVO(InputInvoice invoice) {
        InputInvoiceVO vo = new InputInvoiceVO();
        vo.setId(invoice.getId());
        vo.setInvoiceNo(invoice.getInvoiceNo());
        vo.setInvoiceCode(invoice.getInvoiceCode());
        vo.setInvoiceCategory(invoice.getInvoiceCategory());
        vo.setPartnerId(invoice.getPartnerId());
        vo.setSellerName(invoice.getSellerName());
        vo.setSellerTaxNo(invoice.getSellerTaxNo());
        vo.setGrossAmount(invoice.getGrossAmount());
        vo.setTaxRate(invoice.getTaxRate());
        vo.setTaxAmount(invoice.getTaxAmount());
        vo.setNetAmount(invoice.getNetAmount());
        vo.setBusinessMode(invoice.getBusinessMode());
        vo.setDeptId(invoice.getDeptId());
        vo.setContractId(invoice.getContractId());
        vo.setBillId(invoice.getBillId());
        if (invoice.getInvoiceDate() != null) {
            vo.setInvoiceDate(invoice.getInvoiceDate().toString());
        }
        vo.setStatus(invoice.getStatus());
        vo.setVerifyResult(invoice.getVerifyResult());
        vo.setVerifyComment(invoice.getVerifyComment());
        vo.setVerifiedBy(invoice.getVerifiedBy());
        if (invoice.getVerifiedTime() != null) {
            vo.setVerifiedTime(invoice.getVerifiedTime().toString());
        }
        vo.setImageUrl(invoice.getImageUrl());
        vo.setRemark(invoice.getRemark());
        vo.setCreateBy(invoice.getCreateBy());
        if (invoice.getCreateTime() != null) {
            vo.setCreateTime(invoice.getCreateTime().toString());
        }

        // 填充关联账单信息
        if (invoice.getBillId() != null) {
            Bill bill = billMapper.selectById(invoice.getBillId());
            if (bill != null) {
                vo.setBillGrossAmount(bill.getGrossAmount());
                vo.setDifferenceAmount(invoice.getGrossAmount().subtract(bill.getGrossAmount()));
            }
        }
        return vo;
    }
}
```

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IInputInvoiceService.java backend/src/main/java/com/mallmanagesystem/service/impl/InputInvoiceServiceImpl.java
git commit -m "feat(invoice): add InputInvoiceService with verify and discrepancy logic (Phase 1-B Task 6)"
```

---

### Task 7: Controller — InputInvoiceController

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/InputInvoiceController.java`

**Context:** Follow `PaymentWriteOffController` pattern. Permissions use `joint:invoice:verify:*` prefix.

- [ ] **Step 1: Create InputInvoiceController**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.service.IInputInvoiceService;
import com.mallmanagesystem.vo.InputInvoiceVO;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/joint/input-invoice")
@RequiredArgsConstructor
public class InputInvoiceController {

    private final IInputInvoiceService inputInvoiceService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('joint:invoice:verify:create')")
    @Log(module = "进项发票核验", function = "发票录入", description = "录入进项发票",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody InputInvoiceCreateDTO dto) {
        return inputInvoiceService.create(dto);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('joint:invoice:verify:list')")
    public Result<PageResult<InputInvoiceVO>> page(InputInvoiceQueryDTO dto) {
        return inputInvoiceService.page(dto);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:invoice:verify:list')")
    public Result<InputInvoiceVO> detail(@PathVariable Long id) {
        return inputInvoiceService.detail(id);
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAuthority('joint:invoice:verify:check')")
    @Log(module = "进项发票核验", function = "发票核验", description = "核验进项发票",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<InvoiceVerifyResultVO> verify(@PathVariable Long id) {
        return inputInvoiceService.verify(id);
    }

    @PostMapping("/{id}/discrepancy")
    @PreAuthorize("hasAuthority('joint:invoice:verify:discrepancy')")
    @Log(module = "进项发票核验", function = "差异处理", description = "处理发票差异",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> handleDiscrepancy(@PathVariable Long id,
                                          @RequestBody InputInvoiceDiscrepancyDTO dto) {
        return inputInvoiceService.handleDiscrepancy(id, dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('joint:invoice:verify:create')")
    @Log(module = "进项发票核验", function = "删除发票", description = "删除进项发票",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return inputInvoiceService.delete(id);
    }

    @GetMapping("/available-bills")
    @PreAuthorize("hasAuthority('joint:invoice:verify:check')")
    public Result<List<InputInvoiceVO>> getAvailableBills(@RequestParam Long partnerId) {
        return inputInvoiceService.getAvailableBills(partnerId);
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/InputInvoiceController.java
git commit -m "feat(invoice): add InputInvoiceController with verify endpoints (Phase 1-B Task 7)"
```

---

### Task 8: Test — 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/invoice/InputInvoiceServiceTest.java`

**Context:** Follow `PaymentWriteOffServiceTest` patterns with Mockito. Tests in `com.mallmanagesystem.invoice` package may not be detected by Maven Surefire — use direct JUnit runner if needed.

**Test compile command:**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile test-compile -q
```

**Test run command (if Surefire doesn't detect):**
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt -q && java -cp "target/test-classes;target/classes;$(cat /tmp/cp.txt)" org.junit.runner.JUnitCore com.mallmanagesystem.invoice.InputInvoiceServiceTest
```

- [ ] **Step 1: Write unit tests**

```java
package com.mallmanagesystem.invoice;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.InputInvoiceCreateDTO;
import com.mallmanagesystem.dto.InputInvoiceDiscrepancyDTO;
import com.mallmanagesystem.dto.InputInvoiceQueryDTO;
import com.mallmanagesystem.entity.Bill;
import com.mallmanagesystem.entity.InputInvoice;
import com.mallmanagesystem.mapper.BillMapper;
import com.mallmanagesystem.mapper.InputInvoiceMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.impl.InputInvoiceServiceImpl;
import com.mallmanagesystem.vo.InvoiceVerifyResultVO;
import com.mallmanagesystem.vo.InputInvoiceVO;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class InputInvoiceServiceTest {

    @Mock
    private InputInvoiceMapper inputInvoiceMapper;

    @Mock
    private BillMapper billMapper;

    @Mock
    private NotificationHelper notificationHelper;

    @InjectMocks
    private InputInvoiceServiceImpl service;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void testCreate_Success() {
        when(inputInvoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(inputInvoiceMapper.insert(any(InputInvoice.class))).thenReturn(1);

        InputInvoiceCreateDTO dto = new InputInvoiceCreateDTO();
        dto.setInvoiceNo("INV-2026-001");
        dto.setPartnerId(100L);
        dto.setGrossAmount(new BigDecimal("10000.00"));
        dto.setTaxRate(new BigDecimal("0.13"));
        dto.setTaxAmount(new BigDecimal("1150.44"));
        dto.setNetAmount(new BigDecimal("8849.56"));
        dto.setInvoiceDate("2026-05-01");

        Result<Long> result = service.create(dto);

        assertTrue(result.isSuccess());
        verify(inputInvoiceMapper).insert(any(InputInvoice.class));
    }

    @Test
    public void testCreate_DuplicateInvoiceNo() {
        when(inputInvoiceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        InputInvoiceCreateDTO dto = new InputInvoiceCreateDTO();
        dto.setInvoiceNo("INV-2026-001");
        dto.setPartnerId(100L);
        dto.setGrossAmount(new BigDecimal("10000.00"));

        Result<Long> result = service.create(dto);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("已存在"));
    }

    @Test
    public void testVerify_AmountMatch() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV-2026-001");
        invoice.setPartnerId(100L);
        invoice.setStatus("DRAFT");
        invoice.setGrossAmount(new BigDecimal("10000.00"));
        invoice.setCreateBy("testUser");

        Bill bill = new Bill();
        bill.setId(200L);
        bill.setDirection("PAYABLE");
        bill.setGrossAmount(new BigDecimal("10000.00"));
        bill.setDeleted(0);

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(bill);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        assertTrue(result.isSuccess());
        assertEquals("MATCH", result.getData().getVerifyResult());
        assertEquals(Long.valueOf(200L), result.getData().getMatchedBillId());
    }

    @Test
    public void testVerify_AmountMismatch() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV-2026-001");
        invoice.setPartnerId(100L);
        invoice.setStatus("DRAFT");
        invoice.setGrossAmount(new BigDecimal("12000.00"));
        invoice.setCreateBy("testUser");

        Bill bill = new Bill();
        bill.setId(200L);
        bill.setDirection("PAYABLE");
        bill.setGrossAmount(new BigDecimal("10000.00"));
        bill.setDeleted(0);

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(bill);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        assertTrue(result.isSuccess());
        assertEquals("MISMATCH", result.getData().getVerifyResult());
        assertEquals(new BigDecimal("2000.00"), result.getData().getDifference());
    }

    @Test
    public void testVerify_NoMatchingBill() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV-2026-001");
        invoice.setPartnerId(100L);
        invoice.setStatus("DRAFT");
        invoice.setGrossAmount(new BigDecimal("10000.00"));
        invoice.setCreateBy("testUser");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(billMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        Result<InvoiceVerifyResultVO> result = service.verify(1L);

        assertTrue(result.isSuccess());
        assertEquals("MISMATCH", result.getData().getVerifyResult());
        assertTrue(result.getData().getMessage().contains("未找到"));
    }

    @Test
    public void testHandleDiscrepancy_ForceVerify() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setInvoiceNo("INV-2026-001");
        invoice.setStatus("DISCREPANCY");
        invoice.setCreateBy("testUser");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(inputInvoiceMapper.update(any(), any())).thenReturn(1);

        InputInvoiceDiscrepancyDTO dto = new InputInvoiceDiscrepancyDTO();
        dto.setAction("FORCE_VERIFY");
        dto.setComment("人工确认发票金额无误");

        Result<Void> result = service.handleDiscrepancy(1L, dto);

        assertTrue(result.isSuccess());
    }

    @Test
    public void testDelete_Success() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setStatus("DRAFT");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);
        when(inputInvoiceMapper.deleteById(1L)).thenReturn(1);

        Result<Void> result = service.delete(1L);

        assertTrue(result.isSuccess());
        verify(inputInvoiceMapper).deleteById(1L);
    }

    @Test
    public void testDelete_NonDraftRejected() {
        InputInvoice invoice = new InputInvoice();
        invoice.setId(1L);
        invoice.setStatus("VERIFIED");

        when(inputInvoiceMapper.selectById(1L)).thenReturn(invoice);

        Result<Void> result = service.delete(1L);

        assertFalse(result.isSuccess());
        assertTrue(result.getMessage().contains("仅待核验"));
    }
}
```

- [ ] **Step 2: Compile and run tests**

Run:
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile test-compile -q
```

Then:
```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt -q && java -cp "target/test-classes;target/classes;$(cat /tmp/cp.txt)" org.junit.runner.JUnitCore com.mallmanagesystem.invoice.InputInvoiceServiceTest
```

Expected: 8 tests pass

- [ ] **Step 3: Commit**

```bash
git add backend/src/test/java/com/mallmanagesystem/invoice/InputInvoiceServiceTest.java
git commit -m "test(invoice): add InputInvoiceService unit tests (Phase 1-B Task 8)"
```

---

### Task 9: 文档更新

**Files:**
- Modify: `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md` (附录 B)

- [ ] **Step 1: Update spec appendix B**

Update line 5 of 附录 B to mark Plan 1-B complete:

```
5. 🔄 **Phase 1 进行中**：
   - ✅ **Plan 1-A 已完成（2026-05-04）**：联营付款闭环（10 tasks）
   - ✅ **Plan 1-B 已完成（2026-05-04）**：进项发票录入核验（8 tasks）— input_invoice 表、按钮权限、通知模板、Entity/Mapper/DTO/VO、Service（录入/核验/差异处理）、Controller、单元测试
   - ⬜ Plan 1-C：通用销售报表 R1~R8 + 报表基础设施
   - ⬜ Plan 1-D：联营专项报表 R9~R12
```

- [ ] **Step 2: Commit**

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md
git commit -m "docs: mark Phase 1-B complete in design spec"
```
