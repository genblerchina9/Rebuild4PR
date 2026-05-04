# Phase 1-A: 联营付款闭环 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现联营月结 → 应付账单 → 工作流审批 → 付款单 → 销账的完整付款闭环，打通联营业务资金流。

**Architecture:** 复用现有 Bill（direction=PAYABLE）+ PaymentRecord（direction=OUT）+ PaymentRecordBill 实体。新增：月结确认后自动生成应付账单、SUPPLIER_PAYMENT 工作流注册与回调、付款销账逻辑、PAYMENT_* 通知模板。遵循 BillWorkflowCallback 模式创建 SupplierPaymentWorkflowCallback。

**Tech Stack:** Java 8, Spring Boot 2.x, MyBatis-Plus, Lombok, 工作流引擎, 通知中心

---

## File Structure

| 操作 | 文件 | 职责 |
|------|------|------|
| Create | `database/sql/160_supplier_payment_wf_type.sql` | 注册 SUPPLIER_PAYMENT 工作流业务类型 |
| Create | `database/sql/161_payment_notification_templates.sql` | PAYMENT_* 通知模板 INSERT |
| Create | `database/sql/162_payment_menu_permissions.sql` | 联营付款菜单权限 |
| Create | `backend/.../workflow/handler/SupplierPaymentWorkflowCallback.java` | 付款审批工作流回调 |
| Create | `backend/.../service/IPaymentWriteOffService.java` | 付款销账服务接口 |
| Create | `backend/.../service/impl/PaymentWriteOffServiceImpl.java` | 付款销账服务实现 |
| Create | `backend/.../controller/PaymentWriteOffController.java` | 付款销账 API |
| Create | `backend/.../dto/PaymentWriteOffDTO.java` | 销账请求 DTO |
| Create | `backend/.../dto/PayableBillDTO.java` | 应付账单查询 DTO |
| Create | `backend/.../dto/PaymentOutDTO.java` | 付款登记 DTO（OUT方向） |
| Create | `backend/.../vo/PayableBillVO.java` | 应付账单 VO |
| Create | `backend/.../vo/PaymentWriteOffVO.java` | 销账结果 VO |
| Create | `backend/.../mapper/PaymentWriteOffMapper.java` | 销账相关查询 |
| Create | `backend/.../mapper/xml/PaymentWriteOffMapper.xml` | 销账 SQL |
| Modify | `backend/.../joint/service/impl/BusinessSettlementServiceImpl.java` | 月结确认后自动生成应付账单 |
| Create | `backend/.../test/PaymentWriteOffServiceTest.java` | 销账服务测试 |
| Create | `backend/.../test/SupplierPaymentCallbackTest.java` | 工作流回调测试 |

---

### Task 1: DDL — 注册 SUPPLIER_PAYMENT 工作流业务类型

**Files:**
- Create: `database/sql/160_supplier_payment_wf_type.sql`

- [ ] **Step 1: 编写 DDL**

```sql
-- =============================================================
-- Phase 1-A · Task 1
-- 注册 SUPPLIER_PAYMENT 工作流业务类型
-- 用于联营月结付款审批流程
-- =============================================================

INSERT INTO wf_business_type (type_code, type_name, type_name_en, parent_code, icon, sort_order, status, deleted, create_time)
VALUES ('SUPPLIER_PAYMENT', '供应商付款', 'Supplier Payment', NULL, NULL, 20, 1, 0, NOW());
```

- [ ] **Step 2: 执行 DDL**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file database/sql/160_supplier_payment_wf_type.sql
```

- [ ] **Step 3: 验证**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT type_code, type_name, status FROM wf_business_type WHERE deleted=0 ORDER BY sort_order"
```
Expected: 包含 SUPPLIER_PAYMENT 行

- [ ] **Step 4: 提交**

```bash
git add database/sql/160_supplier_payment_wf_type.sql && git commit -m "feat(wf): register SUPPLIER_PAYMENT business type (Phase 1-A Task 1)"
```

---

### Task 2: DDL — PAYMENT_* 通知模板

**Files:**
- Create: `database/sql/161_payment_notification_templates.sql`

- [ ] **Step 1: 编写 INSERT 脚本**

```sql
-- =============================================================
-- Phase 1-A · Task 2
-- PAYMENT_* 系列通知模板
-- 联营付款流程各环节的通知
-- =============================================================

INSERT INTO sys_notification_template (template_key, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
('PAYMENT_SUBMITTED', 'APPROVAL', '付款申请待审批 - {bizNo}', '有一笔供应商付款申请（{bizNo}）待审批，请及时处理', '/finance/payment/detail?id={bizId}', 'finance_manager', 0, 'BILL', 'IN_APP', 1),
('PAYMENT_APPROVED', 'BUSINESS', '付款审批通过 - {bizNo}', '供应商付款申请（{bizNo}）已审批通过', '/finance/payment/detail?id={bizId}', 'finance_manager', 1, 'BILL', 'IN_APP', 1),
('PAYMENT_REJECTED', 'APPROVAL', '付款审批驳回 - {bizNo}', '供应商付款申请（{bizNo}）已被驳回', '/finance/payment/detail?id={bizId}', '', 1, 'BILL', 'IN_APP', 1),
('PAYMENT_COMPLETED', 'BUSINESS', '付款完成 - {bizNo}', '供应商付款（{bizNo}）已完成，请确认销账', '/finance/payment/detail?id={bizId}', 'finance_manager', 1, 'BILL', 'IN_APP', 1);
```

- [ ] **Step 2: 执行 DDL**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file database/sql/161_payment_notification_templates.sql
```

- [ ] **Step 3: 验证**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT template_key, type, recipient_roles FROM sys_notification_template WHERE template_key LIKE 'PAYMENT_%' AND deleted=0"
```
Expected: 4 行（SUBMITTED/APPROVED/REJECTED/COMPLETED）

- [ ] **Step 4: 提交**

```bash
git add database/sql/161_payment_notification_templates.sql && git commit -m "feat(notification): add PAYMENT_* notification templates (Phase 1-A Task 2)"
```

---

### Task 3: DDL — 联营付款菜单权限

**Files:**
- Create: `database/sql/162_payment_menu_permissions.sql`

- [ ] **Step 1: 编写菜单 SQL**

先查询联营管理的 parent_id：
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT id, menu_name, parent_id FROM sys_menu WHERE menu_name LIKE '%联营%' AND menu_type='M' AND deleted=0"
```

然后在联营管理目录下新增进项发票核验和付款管理菜单，并添加对应按钮权限。

```sql
-- =============================================================
-- Phase 1-A · Task 3
-- 联营付款菜单与权限
-- 在联营管理下新增：进项发票核验 + 付款管理
-- =============================================================

-- 先查联营管理目录 ID（假设为变量，实际执行时替换）
-- SET @joint_parent_id = (SELECT id FROM sys_menu WHERE menu_name='联营管理' AND menu_type='M' AND deleted=0 LIMIT 1);

-- 进项发票核验（C 型菜单）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '进项发票核验', id, 40, 'joint-invoice-verify', 'joint/invoice/verify', 'C', 1, 1, 'joint:invoice:verify:list', 'FileCheck', 0, NOW()
FROM sys_menu WHERE menu_name='联营管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 付款管理（C 型菜单）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款管理', id, 50, 'joint-payment', 'joint/payment/index', 'C', 1, 1, 'joint:payment:manage:list', 'Banknote', 0, NOW()
FROM sys_menu WHERE menu_name='联营管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 应付账款（C 型菜单 — 放在财务管理下）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '应付账款', id, 25, 'payable-bill', 'finance/payable/index', 'C', 1, 1, 'bill:pay:list', 'FileText', 0, NOW()
FROM sys_menu WHERE menu_name='财务管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 付款管理按钮权限（F 型）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款登记', id, 1, '', '', 'F', 1, 1, 'payment:out:create', '#', 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款审批', id, 2, '', '', 'F', 1, 1, 'payment:out:approve', '#', 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款销账', id, 3, '', '', 'F', 1, 1, 'payment:writeoff', '#', 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '导出', id, 4, '', '', 'F', 1, 1, 'payment:out:export', '#', 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;
```

- [ ] **Step 2: 执行 DDL**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file database/sql/162_payment_menu_permissions.sql
```

- [ ] **Step 3: 验证**

Run:
```bash
cd D:/Rebuild4PR && python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT id, menu_name, menu_type, perms FROM sys_menu WHERE perms LIKE '%payment:out%' OR perms LIKE '%joint:payment%' OR perms LIKE '%bill:pay%' OR perms LIKE '%joint:invoice:verify%' AND deleted=0"
```
Expected: 7 行（4个菜单 + 4个按钮权限，但有重复可能）

- [ ] **Step 4: 提交**

```bash
git add database/sql/162_payment_menu_permissions.sql && git commit -m "feat(menu): add joint payment & invoice verify menus (Phase 1-A Task 3)"
```

---

### Task 4: DTO — PayableBillDTO + PayableBillVO

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/PayableBillDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/PayableBillVO.java`

- [ ] **Step 1: 创建 PayableBillDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 应付账单查询 DTO
 */
@Data
public class PayableBillDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;

    /** 账单来源：JOINT_SETTLEMENT / SELF_PURCHASE / OTHER */
    private String billSource;

    /** 合作方ID */
    private Long partnerId;

    /** 状态筛选 */
    private String status;

    /** 业务管理部门ID */
    private Long deptId;

    /** 开始日期 */
    private String startDate;

    /** 结束日期 */
    private String endDate;

    /** 搜索关键词（账单编号/商户名） */
    private String keyword;
}
```

- [ ] **Step 2: 创建 PayableBillVO**

```java
package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 应付账单 VO
 */
@Data
public class PayableBillVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String billNo;

    /** 方向：PAYABLE */
    private String direction;

    /** 账单来源 */
    private String billSource;

    /** 合作方ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long partnerId;

    /** 合作方名称 */
    private String partnerName;

    /** 业务管理部门ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    /** 部门名称 */
    private String deptName;

    /** 账单金额（含税） */
    private BigDecimal grossAmount;

    /** 账单金额（去税） */
    private BigDecimal netAmount;

    /** 税额 */
    private BigDecimal taxAmount;

    /** 已付金额 */
    private BigDecimal paidAmount;

    /** 未付金额 */
    private BigDecimal unpaidAmount;

    /** 状态 */
    private String status;

    /** 账单日期 */
    private LocalDate billDate;

    /** 到期日期 */
    private LocalDate dueDate;

    /** 关联结算单ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long settlementId;

    /** 关联合同ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 创建时间 */
    private LocalDateTime createTime;
}
```

- [ ] **Step 3: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/PayableBillDTO.java backend/src/main/java/com/mallmanagesystem/vo/PayableBillVO.java && git commit -m "feat(payment): add PayableBillDTO and PayableBillVO (Phase 1-A Task 4)"
```

---

### Task 5: DTO — PaymentWriteOffDTO + PaymentWriteOffVO + PaymentOutDTO

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/PaymentWriteOffDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/dto/PaymentOutDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/vo/PaymentWriteOffVO.java`

- [ ] **Step 1: 创建 PaymentWriteOffDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 付款销账请求 DTO
 */
@Data
public class PaymentWriteOffDTO {

    /** 付款记录ID */
    private Long paymentRecordId;

    /** 销账明细列表 */
    private List<WriteOffItem> items;

    @Data
    public static class WriteOffItem {

        /** 账单ID */
        private Long billId;

        /** 本次销账金额 */
        private BigDecimal writeOffAmount;
    }
}
```

- [ ] **Step 2: 创建 PaymentOutDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 付款登记 DTO（direction=OUT）
 */
@Data
public class PaymentOutDTO {

    /** 合作方ID（商户/供应商） */
    private Long partnerId;

    /** 付款日期 */
    private String paymentDate;

    /** 付款方式：BANK/WECHAT/ALIPAY/CASH/CHECK */
    private String paymentMethod;

    /** 银行回单号 */
    private String bankReceiptNo;

    /** 付款总金额 */
    private BigDecimal totalAmount;

    /** 税率 */
    private BigDecimal taxRate;

    /** 业务管理部门ID */
    private Long deptId;

    /** 备注 */
    private String remark;
}
```

- [ ] **Step 3: 创建 PaymentWriteOffVO**

```java
package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 销账结果 VO
 */
@Data
public class PaymentWriteOffVO {

    /** 付款记录ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paymentRecordId;

    /** 销账前付款总额 */
    private BigDecimal totalPaymentAmount;

    /** 已销账总额 */
    private BigDecimal totalWriteOffAmount;

    /** 剩余未销账金额 */
    private BigDecimal remainingAmount;

    /** 销账是否完成（全部销完） */
    private Boolean fullyWrittenOff;
}
```

- [ ] **Step 4: 编译验证并提交**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/PaymentWriteOffDTO.java backend/src/main/java/com/mallmanagesystem/dto/PaymentOutDTO.java backend/src/main/java/com/mallmanagesystem/vo/PaymentWriteOffVO.java && git commit -m "feat(payment): add payment write-off and out DTOs/VOs (Phase 1-A Task 5)"
```

---

### Task 6: Service — IPaymentWriteOffService 接口 + 实现

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IPaymentWriteOffService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/PaymentWriteOffServiceImpl.java`

- [ ] **Step 1: 创建接口**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;

/**
 * 付款销账服务
 * <p>
 * 处理应付账单查询、付款登记（OUT方向）、付款销账
 */
public interface IPaymentWriteOffService {

    /**
     * 分页查询应付账单
     */
    PageResult<PayableBillVO> getPayableBills(PayableBillDTO dto);

    /**
     * 创建付款记录（direction=OUT）
     */
    Result<Long> createPaymentOut(PaymentOutDTO dto);

    /**
     * 提交付款审批（启动工作流）
     */
    Result<Void> submitPaymentApproval(Long paymentRecordId);

    /**
     * 确认付款（审批通过后手动确认）
     */
    Result<Void> confirmPayment(Long paymentRecordId);

    /**
     * 执行销账（将付款金额分配到对应账单）
     */
    Result<PaymentWriteOffVO> writeOff(PaymentWriteOffDTO dto);

    /**
     * 获取付款记录可销账的应付账单列表
     */
    Result<java.util.List<PayableBillVO>> getAvailableBillsForWriteOff(Long paymentRecordId);
}
```

- [ ] **Step 2: 创建实现**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.entity.PaymentRecordBill;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.mapper.PaymentRecordBillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.service.IPaymentWriteOffService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWriteOffServiceImpl implements IPaymentWriteOffService {

    private final ContractPaymentPlanMapper billMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final PaymentRecordBillMapper paymentRecordBillMapper;

    @Override
    public PageResult<PayableBillVO> getPayableBills(PayableBillDTO dto) {
        // 查询 direction=PAYABLE 的账单
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractPaymentPlan::getDeleted, 0)
                .eq(ContractPaymentPlan::getDirection, "PAYABLE");

        if (dto.getBillSource() != null && !dto.getBillSource().isEmpty()) {
            wrapper.eq(ContractPaymentPlan::getBillSource, dto.getBillSource());
        }
        if (dto.getStatus() != null && !dto.getStatus().isEmpty()) {
            wrapper.eq(ContractPaymentPlan::getStatus, dto.getStatus());
        }
        if (dto.getStartDate() != null && !dto.getStartDate().isEmpty()) {
            wrapper.ge(ContractPaymentPlan::getBillDate, LocalDate.parse(dto.getStartDate()));
        }
        if (dto.getEndDate() != null && !dto.getEndDate().isEmpty()) {
            wrapper.le(ContractPaymentPlan::getBillDate, LocalDate.parse(dto.getEndDate()));
        }
        wrapper.orderByDesc(ContractPaymentPlan::getCreateTime);

        List<ContractPaymentPlan> bills = billMapper.selectList(wrapper);

        int total = bills.size();
        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), total);
        List<ContractPaymentPlan> pageData = bills.subList(start, end);

        List<PayableBillVO> voList = new ArrayList<PayableBillVO>();
        for (ContractPaymentPlan bill : pageData) {
            PayableBillVO vo = new PayableBillVO();
            vo.setId(bill.getId());
            vo.setBillNo(bill.getBillNo());
            vo.setDirection("PAYABLE");
            vo.setBillSource(bill.getBillSource());
            vo.setGrossAmount(bill.getGrossAmount());
            vo.setNetAmount(bill.getNetAmount());
            vo.setTaxAmount(bill.getTaxAmount());
            vo.setPaidAmount(bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO);
            vo.setUnpaidAmount(bill.getGrossAmount().subtract(vo.getPaidAmount()));
            vo.setStatus(bill.getStatus());
            vo.setCreateTime(bill.getCreateTime());
            voList.add(vo);
        }

        return new PageResult<>(voList, (long) total);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> createPaymentOut(PaymentOutDTO dto) {
        PaymentRecord record = new PaymentRecord();
        record.setDirection("OUT");
        record.setMerchantId(dto.getPartnerId());
        record.setPaymentDate(dto.getPaymentDate() != null ? LocalDate.parse(dto.getPaymentDate()) : LocalDate.now());
        record.setPaymentMethod(dto.getPaymentMethod());
        record.setBankReceiptNo(dto.getBankReceiptNo());
        record.setTotalAmount(dto.getTotalAmount());
        record.setTaxRate(dto.getTaxRate());
        record.setDeptId(dto.getDeptId());
        record.setRemark(dto.getRemark());
        record.setStatus("PENDING");

        // 计算税额
        if (dto.getTotalAmount() != null && dto.getTaxRate() != null && dto.getTaxRate().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal divisor = BigDecimal.ONE.add(dto.getTaxRate());
            record.setNetAmount(dto.getTotalAmount().divide(divisor, 2, BigDecimal.ROUND_HALF_UP));
            record.setTaxAmount(dto.getTotalAmount().subtract(record.getNetAmount()));
            record.setGrossAmount(dto.getTotalAmount());
        } else {
            record.setGrossAmount(dto.getTotalAmount());
            record.setNetAmount(dto.getTotalAmount());
            record.setTaxAmount(BigDecimal.ZERO);
        }

        paymentRecordMapper.insert(record);
        log.info("付款记录已创建，id={}, direction=OUT, amount={}", record.getId(), record.getTotalAmount());
        return Result.success(record.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submitPaymentApproval(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }
        if (!"PENDING".equals(record.getStatus())) {
            return Result.error("仅待审核状态的付款记录可提交审批");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "REVIEWING")
                .set(PaymentRecord::getSubmitBy, SecurityUtils.getCurrentUsername())
                .set(PaymentRecord::getSubmitTime, LocalDateTime.now());
        paymentRecordMapper.update(null, wrapper);

        log.info("付款记录已提交审批，id={}", paymentRecordId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> confirmPayment(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(PaymentRecord::getId, paymentRecordId)
                .set(PaymentRecord::getStatus, "CONFIRMED")
                .set(PaymentRecord::getConfirmBy, SecurityUtils.getCurrentUsername())
                .set(PaymentRecord::getConfirmTime, LocalDateTime.now());
        paymentRecordMapper.update(null, wrapper);

        log.info("付款记录已确认，id={}", paymentRecordId);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<PaymentWriteOffVO> writeOff(PaymentWriteOffDTO dto) {
        PaymentRecord record = paymentRecordMapper.selectById(dto.getPaymentRecordId());
        if (record == null) {
            return Result.error("付款记录不存在");
        }
        if (!"CONFIRMED".equals(record.getStatus())) {
            return Result.error("仅已确认的付款记录可执行销账");
        }

        BigDecimal totalWriteOff = BigDecimal.ZERO;

        for (PaymentWriteOffDTO.WriteOffItem item : dto.getItems()) {
            ContractPaymentPlan bill = billMapper.selectById(item.getBillId());
            if (bill == null) {
                return Result.error("账单不存在，id=" + item.getBillId());
            }
            if (!"PAYABLE".equals(bill.getDirection())) {
                return Result.error("仅应付账单可销账，id=" + item.getBillId());
            }

            // 创建付款-账单关联
            PaymentRecordBill prb = new PaymentRecordBill();
            prb.setPaymentRecordId(dto.getPaymentRecordId());
            prb.setPlanId(item.getBillId());
            prb.setBillNo(bill.getBillNo());
            prb.setPaidAmount(item.getWriteOffAmount());
            prb.setPlanUpdateTime(bill.getUpdateTime());
            paymentRecordBillMapper.insert(prb);

            // 更新账单已付金额和状态
            BigDecimal newPaidAmount = (bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO)
                    .add(item.getWriteOffAmount());
            String newStatus = newPaidAmount.compareTo(bill.getGrossAmount()) >= 0 ? "PAID" : "PARTIAL";

            LambdaUpdateWrapper<ContractPaymentPlan> billUpdate = new LambdaUpdateWrapper<>();
            billUpdate.eq(ContractPaymentPlan::getId, item.getBillId())
                    .set(ContractPaymentPlan::getPaidAmount, newPaidAmount)
                    .set(ContractPaymentPlan::getPaidTime, newPaidAmount.compareTo(bill.getGrossAmount()) >= 0 ? LocalDateTime.now() : null)
                    .set(ContractPaymentPlan::getStatus, newStatus);
            billMapper.update(null, billUpdate);

            totalWriteOff = totalWriteOff.add(item.getWriteOffAmount());
        }

        PaymentWriteOffVO vo = new PaymentWriteOffVO();
        vo.setPaymentRecordId(dto.getPaymentRecordId());
        vo.setTotalPaymentAmount(record.getTotalAmount());
        vo.setTotalWriteOffAmount(totalWriteOff);
        vo.setRemainingAmount(record.getTotalAmount().subtract(totalWriteOff));
        vo.setFullyWrittenOff(vo.getRemainingAmount().compareTo(BigDecimal.ZERO) <= 0);

        log.info("销账完成，paymentRecordId={}, writeOffTotal={}", dto.getPaymentRecordId(), totalWriteOff);
        return Result.success(vo);
    }

    @Override
    public Result<List<PayableBillVO>> getAvailableBillsForWriteOff(Long paymentRecordId) {
        PaymentRecord record = paymentRecordMapper.selectById(paymentRecordId);
        if (record == null) {
            return Result.error("付款记录不存在");
        }

        // 查询同一合作方的未完全支付的应付账单
        LambdaQueryWrapper<ContractPaymentPlan> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContractPaymentPlan::getDeleted, 0)
                .eq(ContractPaymentPlan::getDirection, "PAYABLE")
                .in(ContractPaymentPlan::getStatus, "CONFIRMED", "PARTIAL")
                .eq(record.getMerchantId() != null, ContractPaymentPlan::getMerchantId, record.getMerchantId())
                .orderByAsc(ContractPaymentPlan::getCreateTime);

        List<ContractPaymentPlan> bills = billMapper.selectList(wrapper);
        List<PayableBillVO> voList = new ArrayList<PayableBillVO>();
        for (ContractPaymentPlan bill : bills) {
            PayableBillVO vo = new PayableBillVO();
            vo.setId(bill.getId());
            vo.setBillNo(bill.getBillNo());
            vo.setDirection("PAYABLE");
            vo.setGrossAmount(bill.getGrossAmount());
            vo.setPaidAmount(bill.getPaidAmount() != null ? bill.getPaidAmount() : BigDecimal.ZERO);
            vo.setUnpaidAmount(bill.getGrossAmount().subtract(vo.getPaidAmount()));
            vo.setStatus(bill.getStatus());
            voList.add(vo);
        }

        return Result.success(voList);
    }
}
```

- [ ] **Step 3: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

如果编译失败，检查缺失的 import 或字段名，修复后重新编译。

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IPaymentWriteOffService.java backend/src/main/java/com/mallmanagesystem/service/impl/PaymentWriteOffServiceImpl.java && git commit -m "feat(payment): add PaymentWriteOffService with write-off logic (Phase 1-A Task 6)"
```

---

### Task 7: Controller — PaymentWriteOffController

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/PaymentWriteOffController.java`

- [ ] **Step 1: 创建 Controller**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PayableBillDTO;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.service.IPaymentWriteOffService;
import com.mallmanagesystem.vo.PayableBillVO;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 付款销账控制器
 */
@RestController
@RequestMapping("/finance/payment-writeoff")
@RequiredArgsConstructor
public class PaymentWriteOffController {

    private final IPaymentWriteOffService paymentWriteOffService;

    @GetMapping("/payable-bills")
    @PreAuthorize("hasAuthority('bill:pay:list')")
    public Result<PageResult<PayableBillVO>> getPayableBills(PayableBillDTO dto) {
        return Result.success(paymentWriteOffService.getPayableBills(dto));
    }

    @PostMapping("/payment-out")
    @PreAuthorize("hasAuthority('payment:out:create')")
    @Log(module = "付款管理", function = "付款登记", description = "创建付款记录",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> createPaymentOut(@RequestBody PaymentOutDTO dto) {
        return paymentWriteOffService.createPaymentOut(dto);
    }

    @PostMapping("/{id}/submit-approval")
    @PreAuthorize("hasAuthority('payment:out:approve')")
    @Log(module = "付款管理", function = "提交审批", description = "提交付款审批",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitApproval(@PathVariable Long id) {
        return paymentWriteOffService.submitPaymentApproval(id);
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasAuthority('payment:out:approve')")
    @Log(module = "付款管理", function = "确认付款", description = "确认付款完成",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> confirmPayment(@PathVariable Long id) {
        return paymentWriteOffService.confirmPayment(id);
    }

    @PostMapping("/write-off")
    @PreAuthorize("hasAuthority('payment:writeoff')")
    @Log(module = "付款管理", function = "付款销账", description = "执行付款销账",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<PaymentWriteOffVO> writeOff(@RequestBody PaymentWriteOffDTO dto) {
        return paymentWriteOffService.writeOff(dto);
    }

    @GetMapping("/{id}/available-bills")
    @PreAuthorize("hasAuthority('payment:writeoff')")
    public Result<List<PayableBillVO>> getAvailableBills(@PathVariable Long id) {
        return paymentWriteOffService.getAvailableBillsForWriteOff(id);
    }
}
```

- [ ] **Step 2: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/PaymentWriteOffController.java && git commit -m "feat(payment): add PaymentWriteOffController with approval flow (Phase 1-A Task 7)"
```

---

### Task 8: Workflow — SupplierPaymentWorkflowCallback

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/workflow/handler/SupplierPaymentWorkflowCallback.java`

- [ ] **Step 1: 创建工作流回调**

遵循 BillWorkflowCallback 模式，处理 SUPPLIER_PAYMENT 流程事件。

```java
package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.workflow.entity.WfTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 供应商付款工作流回调
 * <p>
 * 处理 SUPPLIER_PAYMENT 审批流程中的状态变更
 * 遵循 BillWorkflowCallback 模式
 */
@Slf4j
@Component
public class SupplierPaymentWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private PaymentRecordMapper paymentRecordMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    public String getBusinessType() {
        return "SUPPLIER_PAYMENT";
    }

    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("供应商付款审批流程开始: paymentRecordId={}, processInstanceId={}", businessId, processInstanceId);
        updatePaymentStatus(businessId, "REVIEWING");
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("供应商付款审批通过: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "CONFIRMED");

        try {
            PaymentRecord record = paymentRecordMapper.selectById(businessId);
            if (record != null) {
                notificationHelper.notify("PAYMENT_APPROVED", businessId,
                        record.getBankReceiptNo() != null ? record.getBankReceiptNo() : "PAY-" + businessId,
                        record.getCreateBy());
            }
        } catch (Exception e) {
            log.warn("发送付款审批通过通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("供应商付款审批驳回: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "REJECTED");

        try {
            PaymentRecord record = paymentRecordMapper.selectById(businessId);
            if (record != null) {
                notificationHelper.notify("PAYMENT_REJECTED", businessId,
                        record.getBankReceiptNo() != null ? record.getBankReceiptNo() : "PAY-" + businessId,
                        record.getCreateBy());
            }
        } catch (Exception e) {
            log.warn("发送付款审批驳回通知失败: {}", e.getMessage());
        }
    }

    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("供应商付款审批流程撤回: paymentRecordId={}", businessId);
        updatePaymentStatus(businessId, "PENDING");
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        return "供应商付款审批-PAY-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/finance/payment/detail?id=" + businessId;
    }

    private void updatePaymentStatus(Long paymentRecordId, String status) {
        try {
            LambdaUpdateWrapper<PaymentRecord> wrapper = new LambdaUpdateWrapper<>();
            wrapper.eq(PaymentRecord::getId, paymentRecordId)
                    .set(PaymentRecord::getStatus, status);
            paymentRecordMapper.update(null, wrapper);
        } catch (Exception e) {
            log.error("更新付款记录状态失败: paymentRecordId={}, status={}", paymentRecordId, status, e);
        }
    }
}
```

- [ ] **Step 2: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/workflow/handler/SupplierPaymentWorkflowCallback.java && git commit -m "feat(wf): add SupplierPaymentWorkflowCallback (Phase 1-A Task 8)"
```

---

### Task 9: Service — 月结确认后自动生成应付账单

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/service/impl/BusinessSettlementServiceImpl.java`

- [ ] **Step 1: 读取当前 BusinessSettlementServiceImpl.java 的 confirmSettlement 方法**

Read the file, locate the `confirmSettlement` method. Understand its current flow.

- [ ] **Step 2: 在 confirmSettlement 方法末尾添加应付账单生成逻辑**

在结算单确认后，自动创建一条 `Bill(direction=PAYABLE, billSource=JOINT_SETTLEMENT)` 记录。需要注入 `ContractPaymentPlanMapper`（如未注入）。

在 `confirmSettlement` 方法末尾（确认成功后）添加：

```java
    // 确认后自动生成应付账单（Phase 1-A：月结→应付闭环）
    try {
        ContractPaymentPlan payableBill = new ContractPaymentPlan();
        payableBill.setBillNo(billNoService.generateBillNo("PAY"));  // 使用编码规则生成
        payableBill.setDirection("PAYABLE");
        payableBill.setBillSource("JOINT_SETTLEMENT");
        payableBill.setContractId(settlement.getContractId());
        payableBill.setMerchantId(settlement.getMerchantId());
        payableBill.setDeptId(settlement.getDeptId());
        payableBill.setGrossAmount(settlement.getMerchantPayableAmount());  // 商户应付金额
        payableBill.setNetAmount(settlement.getMerchantPayableNetAmount()); // 去税金额
        payableBill.setTaxAmount(settlement.getMerchantPayableTaxAmount()); // 税额
        payableBill.setActualAmount(settlement.getMerchantPayableAmount());
        payableBill.setPaidAmount(BigDecimal.ZERO);
        payableBill.setStatus("CONFIRMED");  // 月结已确认，账单直接确认
        payableBill.setBillDate(LocalDate.now());
        payableBill.setDeleted(0);
        contractPaymentPlanMapper.insert(payableBill);
        log.info("月结确认自动生成应付账单，settlementId={}, billId={}", settlementId, payableBill.getId());
    } catch (Exception e) {
        log.error("自动生成应付账单失败，settlementId={}", settlementId, e);
        // 不回滚月结确认，仅记录错误
    }
```

**注意**：实际实现时需根据 BusinessSettlement 实体的实际字段名调整（如 `getMerchantPayableAmount()` 可能需要改为实际存在的方法名）。需先读取 entity 确认字段名。

- [ ] **Step 3: 编译验证**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q
```

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/joint/service/impl/BusinessSettlementServiceImpl.java && git commit -m "feat(settlement): auto-generate payable bill after settlement confirm (Phase 1-A Task 9)"
```

---

### Task 10: Test — PaymentWriteOffService + SupplierPaymentCallback 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/payment/PaymentWriteOffServiceTest.java`
- Create: `backend/src/test/java/com/mallmanagesystem/payment/SupplierPaymentCallbackTest.java`

- [ ] **Step 1: 创建 PaymentWriteOffServiceTest**

```java
package com.mallmanagesystem.payment;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PaymentOutDTO;
import com.mallmanagesystem.dto.PaymentWriteOffDTO;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.entity.PaymentRecord;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.mapper.PaymentRecordBillMapper;
import com.mallmanagesystem.mapper.PaymentRecordMapper;
import com.mallmanagesystem.service.impl.PaymentWriteOffServiceImpl;
import com.mallmanagesystem.vo.PaymentWriteOffVO;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class PaymentWriteOffServiceTest {

    private PaymentWriteOffServiceImpl service;
    private ContractPaymentPlanMapper billMapper;
    private PaymentRecordMapper paymentRecordMapper;
    private PaymentRecordBillMapper paymentRecordBillMapper;

    @Before
    public void setUp() {
        billMapper = mock(ContractPaymentPlanMapper.class);
        paymentRecordMapper = mock(PaymentRecordMapper.class);
        paymentRecordBillMapper = mock(PaymentRecordBillMapper.class);
        service = new PaymentWriteOffServiceImpl(billMapper, paymentRecordMapper, paymentRecordBillMapper);
    }

    @Test
    public void testCreatePaymentOut() {
        when(paymentRecordMapper.insert(any(PaymentRecord.class))).thenReturn(1);

        PaymentOutDTO dto = new PaymentOutDTO();
        dto.setPartnerId(1L);
        dto.setPaymentDate("2026-05-04");
        dto.setPaymentMethod("BANK");
        dto.setTotalAmount(new BigDecimal("10000.00"));
        dto.setTaxRate(new BigDecimal("0.06"));

        Result<Long> result = service.createPaymentOut(dto);
        assertNotNull("应返回付款记录ID", result.getData());
    }

    @Test
    public void testCreatePaymentOutZeroTax() {
        when(paymentRecordMapper.insert(any(PaymentRecord.class))).thenReturn(1);

        PaymentOutDTO dto = new PaymentOutDTO();
        dto.setPartnerId(1L);
        dto.setTotalAmount(new BigDecimal("5000.00"));
        dto.setTaxRate(BigDecimal.ZERO);

        Result<Long> result = service.createPaymentOut(dto);
        assertNotNull(result.getData());
    }

    @Test
    public void testWriteOffSuccess() {
        PaymentRecord record = new PaymentRecord();
        record.setId(100L);
        record.setStatus("CONFIRMED");
        record.setTotalAmount(new BigDecimal("10000.00"));
        when(paymentRecordMapper.selectById(100L)).thenReturn(record);
        when(paymentRecordBillMapper.insert(any())).thenReturn(1);

        ContractPaymentPlan bill = new ContractPaymentPlan();
        bill.setId(200L);
        bill.setDirection("PAYABLE");
        bill.setGrossAmount(new BigDecimal("10000.00"));
        bill.setPaidAmount(BigDecimal.ZERO);
        when(billMapper.selectById(200L)).thenReturn(bill);
        when(billMapper.update(any(), any())).thenReturn(1);

        PaymentWriteOffDTO dto = new PaymentWriteOffDTO();
        dto.setPaymentRecordId(100L);
        PaymentWriteOffDTO.WriteOffItem item = new PaymentWriteOffDTO.WriteOffItem();
        item.setBillId(200L);
        item.setWriteOffAmount(new BigDecimal("10000.00"));
        List<PaymentWriteOffDTO.WriteOffItem> items = new ArrayList<PaymentWriteOffDTO.WriteOffItem>();
        items.add(item);
        dto.setItems(items);

        Result<PaymentWriteOffVO> result = service.writeOff(dto);
        assertNotNull("应返回销账结果", result.getData());
        assertTrue("应已完全销账", result.getData().getFullyWrittenOff());
        assertEquals(new BigDecimal("10000.00"), result.getData().getTotalWriteOffAmount());
    }

    @Test
    public void testWriteOffRejectsNonConfirmed() {
        PaymentRecord record = new PaymentRecord();
        record.setId(100L);
        record.setStatus("PENDING");
        when(paymentRecordMapper.selectById(100L)).thenReturn(record);

        PaymentWriteOffDTO dto = new PaymentWriteOffDTO();
        dto.setPaymentRecordId(100L);
        dto.setItems(new ArrayList<PaymentWriteOffDTO.WriteOffItem>());

        Result<PaymentWriteOffVO> result = service.writeOff(dto);
        assertTrue("非确认状态应返回错误", result.getCode() != 200);
    }
}
```

- [ ] **Step 2: 创建 SupplierPaymentCallbackTest**

```java
package com.mallmanagesystem.payment;

import com.mallmanagesystem.workflow.handler.SupplierPaymentWorkflowCallback;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SupplierPaymentCallbackTest {

    @Test
    public void testGetBusinessType() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("SUPPLIER_PAYMENT", callback.getBusinessType());
    }

    @Test
    public void testGetBusinessTitle() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("供应商付款审批-PAY-123", callback.getBusinessTitle(123L));
    }

    @Test
    public void testGetBusinessUrl() {
        SupplierPaymentWorkflowCallback callback = new SupplierPaymentWorkflowCallback();
        assertEquals("/finance/payment/detail?id=123", callback.getBusinessUrl(123L));
    }
}
```

- [ ] **Step 3: 运行测试**

Run:
```bash
cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && java -cp "target/test-classes;target/classes;$(mvn dependency:build-classpath -q -DincludeScope=test -Dmdep.outputFile=/dev/stdout)" org.junit.runner.JUnitCore com.mallmanagesystem.payment.PaymentWriteOffServiceTest com.mallmanagesystem.payment.SupplierPaymentCallbackTest
```

Expected: OK (7 tests)

- [ ] **Step 4: 提交**

```bash
git add backend/src/test/java/com/mallmanagesystem/payment/ && git commit -m "test(payment): add PaymentWriteOffService and SupplierPaymentCallback tests (Phase 1-A Task 10)"
```

---

### Task 11: 文档更新

**Files:**
- Modify: `docs/superpowers/specs/2026-05-03-self-joint-operation-design.md`

- [ ] **Step 1: 更新附录 B**

将 Phase 1-A 完成状态加入文档。在附录 B 第 5 行后追加：

```markdown
6. ⬜ Phase 1 子计划拆分：1-A 付款闭环 → 1-B 进项发票 → 1-C 通用销售报表 → 1-D 联营专项报表。**Plan 1-A（付款闭环）已于 2026-05-04 完成**。
```

- [ ] **Step 2: 提交**

```bash
git add docs/superpowers/specs/2026-05-03-self-joint-operation-design.md && git commit -m "docs: mark Phase 1-A complete in design spec"
```

---

## Self-Review

### 1. Spec Coverage

| Phase 1 核心交付 ①~⑦ | 对应 Task |
|---|---|
| ② 联营月结 → 应付账单 → 付款审批 → 付款单 → 销账 | Task 4~7, 9 (DTO/Service/Controller + 月结自动生成) |
| ③ 工作流接入：SUPPLIER_PAYMENT | Task 1 (DDL) + Task 8 (Callback) |
| ④ 通知模板：PAYMENT_* 系列 | Task 2 (DDL) |
| ⑦ 报表权限码 + 导出审计 | Task 3 (菜单权限，导出审计留给 1-C 报表基础设施) |
| ① 进项发票录入核验（联营） | **留到 Plan 1-B** |
| ⑤ 通用销售报表 R1~R8 | **留到 Plan 1-C** |
| ⑥ 联营专项报表 R9~R12 | **留到 Plan 1-D** |

### 2. Placeholder Scan

Task 9 的月结生成账单逻辑需要注意 BusinessSettlement 实体的实际字段名，已在 Step 1 标注需要先读取确认。

### 3. Type Consistency

- `PaymentWriteOffDTO.WriteOffItem.billId` (Long) → `ContractPaymentPlan.id` (Long) 一致
- `PaymentOutDTO.totalAmount` (BigDecimal) → `PaymentRecord.totalAmount` (BigDecimal) 一致
- `PayableBillVO.id` (Long + @JsonSerialize) → 前端接收 String 一致
- `SupplierPaymentWorkflowCallback.getBusinessType()` → "SUPPLIER_PAYMENT" → 与 DDL 中 type_code 一致
