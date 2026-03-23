# 收款登记功能实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现独立的收款登记页面，支持单/多账单批量收款、预收款冲抵、凭证/发票只读展示。

**Architecture:** 新增 2 张数据库表（商户预收款 + 冲抵记录），后端新增 3 个 API（批量收款、商户待收账单、预收款余额），前端新增 1 个独立页面。遵循现有 MyBatis-Plus + Vue 3 + Element Plus 技术栈和编码模式。

**Tech Stack:** Java 8 + Spring Boot + MyBatis-Plus / Vue 3 + Element Plus + Lucide Icons / MySQL

**设计规格:** `docs/收款登记/2026-03-23-payment-register-design.md`

**原型参考:** `docs/收款登记原型_v4.html`

---

## 文件结构总览

### 新建文件

| 文件 | 职责 |
|------|------|
| `database/sql/114_prepayment_tables.sql` | 新建 merchant_prepayment + prepayment_offset_record 表 |
| `backend/.../entity/MerchantPrepayment.java` | 预收款实体 |
| `backend/.../entity/PrepaymentOffsetRecord.java` | 冲抵记录实体 |
| `backend/.../mapper/MerchantPrepaymentMapper.java` | 预收款 Mapper 接口 |
| `backend/.../mapper/PrepaymentOffsetRecordMapper.java` | 冲抵记录 Mapper 接口 |
| `backend/.../resources/mapper/MerchantPrepaymentMapper.xml` | 预收款 Mapper XML |
| `backend/.../resources/mapper/PrepaymentOffsetRecordMapper.xml` | 冲抵记录 Mapper XML |
| `backend/.../service/IMerchantPrepaymentService.java` | 预收款 Service 接口 |
| `backend/.../service/impl/MerchantPrepaymentServiceImpl.java` | 预收款 Service 实现 |
| `backend/.../dto/BatchPaymentRegisterDTO.java` | 批量收款 DTO |
| `frontend/src/views/payment/register/index.vue` | 收款登记页面 |

### 修改文件

| 文件 | 修改内容 |
|------|----------|
| `backend/.../controller/ContractPaymentPlanController.java` | 新增 3 个接口端点 |
| `backend/.../service/IContractPaymentPlanService.java` | 新增 batchRegisterPayment 方法签名 |
| `backend/.../service/impl/ContractPaymentPlanServiceImpl.java` | 实现批量收款+冲抵逻辑 |
| `backend/.../mapper/ContractPaymentPlanMapper.java` | 新增 selectPendingByMerchantId 方法 |
| `backend/.../resources/mapper/ContractPaymentPlanMapper.xml` | 新增商户待收账单查询 SQL |
| `frontend/src/api/merchant/paymentPlan.js` | 新增 3 个 API 调用方法 |
| `frontend/src/router/index.js` | 新增收款登记路由 |
| `frontend/src/locales/zh-CN/payment.js` | 新增收款登记 i18n 文案 |
| `frontend/src/locales/en-US/payment.js` | 新增收款登记 i18n 文案 |

---

## Task 1: 数据库迁移 — 新建预收款相关表

**Files:**
- Create: `database/sql/114_prepayment_tables.sql`

- [ ] **Step 1: 创建迁移 SQL 文件**

```sql
-- ============================================================
-- 收款登记 - 预收款冲抵相关表
-- 执行时间: 2026-03-23
-- 功能: 新建商户预收款表和冲抵记录表，支持收款登记的预收款冲抵功能
-- ============================================================

-- 1. 商户预收款表
CREATE TABLE IF NOT EXISTS `merchant_prepayment` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID（merchant_info.id）',
  `prepayment_type` VARCHAR(30) NOT NULL COMMENT '预收款类型：INTENTION_DEPOSIT/RENOVATION_DEPOSIT/UTILITY_DEPOSIT/OVERPAYMENT/OTHER',
  `total_amount` DECIMAL(12,2) NOT NULL COMMENT '原始金额',
  `used_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已冲抵金额',
  `balance` DECIMAL(12,2) NOT NULL COMMENT '可用余额',
  `source_no` VARCHAR(64) DEFAULT NULL COMMENT '来源单号',
  `receive_date` DATE DEFAULT NULL COMMENT '收款日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE/EXHAUSTED/REFUNDED',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除 0否 1是',
  `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
  `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户预收款表';

-- 2. 预收款冲抵记录表
CREATE TABLE IF NOT EXISTS `prepayment_offset_record` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `prepayment_id` BIGINT NOT NULL COMMENT '预收款ID',
  `plan_id` BIGINT NOT NULL COMMENT '账单ID（contract_payment_plan.id）',
  `bill_no` VARCHAR(32) DEFAULT NULL COMMENT '账单编号',
  `offset_amount` DECIMAL(12,2) NOT NULL COMMENT '冲抵金额',
  `offset_date` DATE NOT NULL COMMENT '冲抵日期',
  `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '批次号',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除 0否 1是',
  `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_prepayment_id` (`prepayment_id`),
  KEY `idx_plan_id` (`plan_id`),
  KEY `idx_batch_no` (`batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预收款冲抵记录表';
```

- [ ] **Step 2: 在 MySQL 中执行迁移**

Run: `mysql -u root -p mall_manage < database/sql/114_prepayment_tables.sql`
（或通过项目的数据库管理工具执行）

- [ ] **Step 3: Commit**

```bash
git add database/sql/114_prepayment_tables.sql
git commit -m "feat(db): add merchant_prepayment and prepayment_offset_record tables"
```

---

## Task 2: 后端实体类 — MerchantPrepayment + PrepaymentOffsetRecord

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/MerchantPrepayment.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/PrepaymentOffsetRecord.java`

- [ ] **Step 1: 创建 MerchantPrepayment 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_prepayment")
public class MerchantPrepayment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("prepayment_type")
    private String prepaymentType;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("used_amount")
    private BigDecimal usedAmount;

    @TableField("balance")
    private BigDecimal balance;

    @TableField("source_no")
    private String sourceNo;

    @TableField("receive_date")
    private LocalDate receiveDate;

    @TableField("status")
    private String status;

    @TableField("remark")
    private String remark;

    @TableField("deleted")
    @TableLogic
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 2: 创建 PrepaymentOffsetRecord 实体**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("prepayment_offset_record")
public class PrepaymentOffsetRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("prepayment_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long prepaymentId;

    @TableField("plan_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long planId;

    @TableField("bill_no")
    private String billNo;

    @TableField("offset_amount")
    private BigDecimal offsetAmount;

    @TableField("offset_date")
    private LocalDate offsetDate;

    @TableField("batch_no")
    private String batchNo;

    @TableField("remark")
    private String remark;

    @TableField("deleted")
    @TableLogic
    private Integer deleted;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
```

- [ ] **Step 3: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/MerchantPrepayment.java backend/src/main/java/com/mallmanagesystem/entity/PrepaymentOffsetRecord.java
git commit -m "feat(entity): add MerchantPrepayment and PrepaymentOffsetRecord entities"
```

---

## Task 3: 后端 Mapper 层 — 预收款查询 + 商户待收账单查询

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/MerchantPrepaymentMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/PrepaymentOffsetRecordMapper.java`
- Create: `backend/src/main/resources/mapper/MerchantPrepaymentMapper.xml`
- Create: `backend/src/main/resources/mapper/PrepaymentOffsetRecordMapper.xml`
- Modify: `backend/src/main/java/com/mallmanagesystem/mapper/ContractPaymentPlanMapper.java`
- Modify: `backend/src/main/resources/mapper/ContractPaymentPlanMapper.xml`

- [ ] **Step 1: 创建 MerchantPrepaymentMapper 接口**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantPrepayment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface MerchantPrepaymentMapper extends BaseMapper<MerchantPrepayment> {

    /** 查询商户可用预收款列表，按收款日期升序（先收先抵） */
    List<MerchantPrepayment> selectAvailableByMerchantId(@Param("merchantId") Long merchantId);

    /** 查询商户可用预收款总余额 */
    BigDecimal selectBalanceByMerchantId(@Param("merchantId") Long merchantId);

    /** 扣减预收款余额（行锁防超扣） */
    int deductBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);
}
```

- [ ] **Step 2: 创建 MerchantPrepaymentMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.MerchantPrepaymentMapper">

    <select id="selectAvailableByMerchantId" resultType="com.mallmanagesystem.entity.MerchantPrepayment">
        SELECT * FROM merchant_prepayment
        WHERE merchant_id = #{merchantId}
          AND status = 'AVAILABLE'
          AND balance > 0
          AND deleted = 0
        ORDER BY receive_date ASC, id ASC
    </select>

    <select id="selectBalanceByMerchantId" resultType="java.math.BigDecimal">
        SELECT COALESCE(SUM(balance), 0) FROM merchant_prepayment
        WHERE merchant_id = #{merchantId}
          AND status = 'AVAILABLE'
          AND deleted = 0
    </select>

    <update id="deductBalance">
        UPDATE merchant_prepayment
        SET used_amount = used_amount + #{amount},
            balance = balance - #{amount},
            status = CASE WHEN balance - #{amount} &lt;= 0 THEN 'EXHAUSTED' ELSE status END,
            update_time = NOW()
        WHERE id = #{id}
          AND balance >= #{amount}
          AND deleted = 0
    </update>

</mapper>
```

- [ ] **Step 3: 创建 PrepaymentOffsetRecordMapper 接口**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.PrepaymentOffsetRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PrepaymentOffsetRecordMapper extends BaseMapper<PrepaymentOffsetRecord> {
}
```

- [ ] **Step 4: 创建 PrepaymentOffsetRecordMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.PrepaymentOffsetRecordMapper">
</mapper>
```

- [ ] **Step 5: 在 ContractPaymentPlanMapper.java 中新增方法**

在现有 Mapper 接口中添加：

```java
/** 按商户ID查询待收账单（通过 merchant_contract JOIN） */
List<ContractPaymentPlan> selectPendingByMerchantId(@Param("merchantId") Long merchantId);
```

- [ ] **Step 6: 在 ContractPaymentPlanMapper.xml 中新增 SQL**

```xml
<select id="selectPendingByMerchantId" resultType="com.mallmanagesystem.entity.ContractPaymentPlan">
    SELECT cpp.*
    FROM contract_payment_plan cpp
    INNER JOIN merchant_contract mc ON cpp.contract_id = mc.id
    WHERE mc.merchant_id = #{merchantId}
      AND cpp.status IN ('CONFIRMED', 'PARTIAL', 'OVERDUE')
      AND cpp.deleted = 0
      AND mc.deleted = 0
    ORDER BY cpp.due_date ASC, cpp.id ASC
</select>
```

- [ ] **Step 7: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/MerchantPrepaymentMapper.java \
  backend/src/main/java/com/mallmanagesystem/mapper/PrepaymentOffsetRecordMapper.java \
  backend/src/main/resources/mapper/MerchantPrepaymentMapper.xml \
  backend/src/main/resources/mapper/PrepaymentOffsetRecordMapper.xml \
  backend/src/main/java/com/mallmanagesystem/mapper/ContractPaymentPlanMapper.java \
  backend/src/main/resources/mapper/ContractPaymentPlanMapper.xml
git commit -m "feat(mapper): add prepayment mappers and pending-by-merchant query"
```

---

## Task 4: 后端 DTO — 批量收款请求体

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/dto/BatchPaymentRegisterDTO.java`

- [ ] **Step 1: 创建 BatchPaymentRegisterDTO**

```java
package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

@Data
public class BatchPaymentRegisterDTO {

    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    @NotNull(message = "收款日期不能为空")
    private String paymentDate;

    private String paymentMethod;

    private String bankReceiptNo;

    private String remark;

    @NotEmpty(message = "至少选择一个账单")
    @Valid
    private List<BillPaymentItem> billPayments;

    private BigDecimal totalOffsetAmount;

    @Data
    public static class BillPaymentItem {

        @NotNull(message = "账单ID不能为空")
        private Long planId;

        @NotNull(message = "收款金额不能为空")
        @DecimalMin(value = "0", message = "收款金额不能为负数")
        private BigDecimal paidAmount;

        private BigDecimal lateFeeAmount;

        private BigDecimal offsetAmount;

        /** 乐观锁：页面加载时记录的 updateTime */
        private String updateTime;
    }
}
```

- [ ] **Step 2: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/dto/BatchPaymentRegisterDTO.java
git commit -m "feat(dto): add BatchPaymentRegisterDTO for batch payment registration"
```

---

## Task 5: 后端 Service 层 — 预收款服务 + 批量收款逻辑

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IMerchantPrepaymentService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/MerchantPrepaymentServiceImpl.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/IContractPaymentPlanService.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/ContractPaymentPlanServiceImpl.java`

- [ ] **Step 1: 创建 IMerchantPrepaymentService 接口**

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.MerchantPrepayment;

import java.math.BigDecimal;

public interface IMerchantPrepaymentService extends IService<MerchantPrepayment> {

    /** 查询商户可用预收款总余额 */
    BigDecimal getBalanceByMerchantId(Long merchantId);

    /** 执行冲抵扣减（在调用方事务中执行） */
    void deductForOffset(Long merchantId, BigDecimal totalOffsetAmount, String batchNo,
                         java.util.List<com.mallmanagesystem.dto.BatchPaymentRegisterDTO.BillPaymentItem> billPayments,
                         String paymentDate);
}
```

- [ ] **Step 2: 创建 MerchantPrepaymentServiceImpl**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.dto.BatchPaymentRegisterDTO.BillPaymentItem;
import com.mallmanagesystem.entity.MerchantPrepayment;
import com.mallmanagesystem.entity.PrepaymentOffsetRecord;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.MerchantPrepaymentMapper;
import com.mallmanagesystem.mapper.PrepaymentOffsetRecordMapper;
import com.mallmanagesystem.service.IMerchantPrepaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantPrepaymentServiceImpl
        extends ServiceImpl<MerchantPrepaymentMapper, MerchantPrepayment>
        implements IMerchantPrepaymentService {

    private final MerchantPrepaymentMapper prepaymentMapper;
    private final PrepaymentOffsetRecordMapper offsetRecordMapper;

    @Override
    public BigDecimal getBalanceByMerchantId(Long merchantId) {
        BigDecimal balance = prepaymentMapper.selectBalanceByMerchantId(merchantId);
        return balance != null ? balance : BigDecimal.ZERO;
    }

    @Override
    public void deductForOffset(Long merchantId, BigDecimal totalOffsetAmount, String batchNo,
                                List<BillPaymentItem> billPayments, String paymentDate) {
        if (totalOffsetAmount == null || totalOffsetAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        // 1. 查询可用预收款（按收款日期升序）
        List<MerchantPrepayment> availableList = prepaymentMapper.selectAvailableByMerchantId(merchantId);
        BigDecimal totalAvailable = BigDecimal.ZERO;
        for (MerchantPrepayment mp : availableList) {
            totalAvailable = totalAvailable.add(mp.getBalance());
        }
        if (totalAvailable.compareTo(totalOffsetAmount) < 0) {
            throw BusinessException.badRequest("预收款余额不足，可用余额：" + totalAvailable);
        }

        // 2. 从预收款中逐笔扣减
        BigDecimal remaining = totalOffsetAmount;
        for (MerchantPrepayment mp : availableList) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;
            BigDecimal deduct = mp.getBalance().min(remaining);
            int rows = prepaymentMapper.deductBalance(mp.getId(), deduct);
            if (rows == 0) {
                throw BusinessException.badRequest("预收款余额扣减失败（并发冲突），请刷新后重试");
            }
            remaining = remaining.subtract(deduct);
        }

        // 3. 为每个账单创建冲抵记录
        LocalDate offsetDate = LocalDate.parse(paymentDate);
        for (BillPaymentItem item : billPayments) {
            if (item.getOffsetAmount() != null && item.getOffsetAmount().compareTo(BigDecimal.ZERO) > 0) {
                PrepaymentOffsetRecord record = new PrepaymentOffsetRecord();
                // prepaymentId 在简化模式下不精确关联单笔预收款，设为 merchantId 便于审计
                record.setPlanId(item.getPlanId());
                record.setOffsetAmount(item.getOffsetAmount());
                record.setOffsetDate(offsetDate);
                record.setBatchNo(batchNo);
                offsetRecordMapper.insert(record);
            }
        }

        log.info("商户 {} 冲抵成功，冲抵总额: {}, 批次号: {}", merchantId, totalOffsetAmount, batchNo);
    }
}
```

- [ ] **Step 3: 在 IContractPaymentPlanService 中新增方法签名**

在现有接口中添加：

```java
/** 批量收款登记 */
boolean batchRegisterPayment(BatchPaymentRegisterDTO dto);

/** 按商户ID查询待收账单 */
List<ContractPaymentPlan> getPendingByMerchantId(Long merchantId);
```

- [ ] **Step 4: 在 ContractPaymentPlanServiceImpl 中实现批量收款**

在现有 Service 实现中添加依赖注入和两个方法：

新增依赖（在已有 final 字段区域添加）：
```java
private final IMerchantPrepaymentService prepaymentService;
private final ContractPaymentPlanMapper paymentPlanMapper;
```

新增方法：
```java
@Override
public List<ContractPaymentPlan> getPendingByMerchantId(Long merchantId) {
    return baseMapper.selectPendingByMerchantId(merchantId);
}

@Override
@Transactional(rollbackFor = Exception.class)
public boolean batchRegisterPayment(BatchPaymentRegisterDTO dto) {
    String batchNo = "BATCH-" + System.currentTimeMillis();

    // 1. 处理冲抵
    BigDecimal totalOffset = dto.getTotalOffsetAmount();
    if (totalOffset != null && totalOffset.compareTo(BigDecimal.ZERO) > 0) {
        prepaymentService.deductForOffset(
                dto.getMerchantId(), totalOffset, batchNo,
                dto.getBillPayments(), dto.getPaymentDate());
    }

    // 2. 逐笔登记收款
    for (BatchPaymentRegisterDTO.BillPaymentItem item : dto.getBillPayments()) {
        BigDecimal totalForBill = item.getPaidAmount();
        // 加上冲抵金额
        if (item.getOffsetAmount() != null && item.getOffsetAmount().compareTo(BigDecimal.ZERO) > 0) {
            totalForBill = totalForBill.add(item.getOffsetAmount());
        }
        if (totalForBill.compareTo(BigDecimal.ZERO) <= 0) {
            continue; // 跳过金额为0的账单
        }

        // 复用现有单笔收款逻辑
        BigDecimal lateFee = item.getLateFeeAmount() != null ? item.getLateFeeAmount() : BigDecimal.ZERO;
        this.registerPayment(item.getPlanId(), totalForBill, lateFee);
    }

    log.info("批量收款登记成功，商户: {}, 账单数: {}, 批次号: {}",
            dto.getMerchantId(), dto.getBillPayments().size(), batchNo);
    return true;
}
```

- [ ] **Step 5: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IMerchantPrepaymentService.java \
  backend/src/main/java/com/mallmanagesystem/service/impl/MerchantPrepaymentServiceImpl.java \
  backend/src/main/java/com/mallmanagesystem/service/IContractPaymentPlanService.java \
  backend/src/main/java/com/mallmanagesystem/service/impl/ContractPaymentPlanServiceImpl.java
git commit -m "feat(service): implement batch payment registration with prepayment offset"
```

---

## Task 6: 后端 Controller 层 — 新增 3 个 API 端点

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/ContractPaymentPlanController.java`

- [ ] **Step 1: 新增批量收款登记端点**

```java
@PostMapping("/batch-register")
@PreAuthorize("hasAuthority('merchant:paymentPlan:pay')")
@Log(module = "收付计划", function = "批量收款登记", description = "批量收款登记",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
public Result<Void> batchRegisterPayment(@RequestBody @Valid BatchPaymentRegisterDTO dto) {
    try {
        boolean result = paymentPlanService.batchRegisterPayment(dto);
        if (result) {
            return Result.success();
        }
        return Result.error("批量收款登记失败");
    } catch (Exception e) {
        log.error("批量收款登记失败, merchantId: {}", dto.getMerchantId(), e);
        return Result.error(e.getMessage());
    }
}
```

- [ ] **Step 2: 新增商户待收账单查询端点**

```java
@GetMapping("/pending-by-merchant/{merchantId}")
@PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
public Result<List<ContractPaymentPlan>> getPendingByMerchant(@PathVariable Long merchantId) {
    try {
        List<ContractPaymentPlan> list = paymentPlanService.getPendingByMerchantId(merchantId);
        return Result.success(list);
    } catch (Exception e) {
        log.error("查询商户待收账单失败, merchantId: {}", merchantId, e);
        return Result.error(e.getMessage());
    }
}
```

- [ ] **Step 3: 新增商户预收款余额查询端点**

需要注入 `IMerchantPrepaymentService`，然后添加端点：

```java
@GetMapping("/prepayment-balance/{merchantId}")
@PreAuthorize("hasAuthority('merchant:paymentPlan:list')")
public Result<BigDecimal> getPrepaymentBalance(@PathVariable Long merchantId) {
    try {
        BigDecimal balance = prepaymentService.getBalanceByMerchantId(merchantId);
        return Result.success(balance);
    } catch (Exception e) {
        log.error("查询预收款余额失败, merchantId: {}", merchantId, e);
        return Result.error(e.getMessage());
    }
}
```

- [ ] **Step 4: 添加 import 和依赖注入**

在 Controller 文件顶部添加必要的 import，在 final 字段区域添加：
```java
private final IMerchantPrepaymentService prepaymentService;
```

- [ ] **Step 5: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/ContractPaymentPlanController.java
git commit -m "feat(api): add batch-register, pending-by-merchant, prepayment-balance endpoints"
```

---

## Task 7: 前端 API 层 — 新增 3 个 API 调用方法

**Files:**
- Modify: `frontend/src/api/merchant/paymentPlan.js`

- [ ] **Step 1: 在 paymentPlanApi 对象中新增 3 个方法**

```javascript
/** 批量收款登记 */
batchRegisterPayment(data) {
  return request({
    url: `${BASE_URL}/batch-register`,
    method: 'post',
    data
  })
},

/** 按商户ID查询待收账单 */
getPendingByMerchant(merchantId) {
  return request({
    url: `${BASE_URL}/pending-by-merchant/${merchantId}`,
    method: 'get'
  })
},

/** 查询商户预收款余额 */
getPrepaymentBalance(merchantId) {
  return request({
    url: `${BASE_URL}/prepayment-balance/${merchantId}`,
    method: 'get'
  })
},
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/api/merchant/paymentPlan.js
git commit -m "feat(api): add batch register, pending bills, and prepayment balance API calls"
```

---

## Task 8: 前端 i18n — 新增收款登记文案

**Files:**
- Modify: `frontend/src/locales/zh-CN/payment.js`
- Modify: `frontend/src/locales/en-US/payment.js`

- [ ] **Step 1: 在 zh-CN/payment.js 的 paymentMgmt 下新增 register 键**

```javascript
register: {
  title: '收款登记',
  merchantSelect: '请选择商户',
  paymentDate: '收款日期',
  paymentMethod: '收款方式',
  bankReceiptNo: '银行回单号',
  receiver: '收款人',
  remark: '备注',
  billDetail: '账单明细',
  selectBill: '选择账单',
  billNo: '账单编号',
  contractNo: '合同编号',
  period: '账单周期',
  dueDate: '到期日',
  billAmount: '账单金额',
  paidAmount: '已收金额',
  owedAmount: '欠款金额',
  thisPayment: '本次收款',
  lateFee: '滞纳金',
  prepaymentOffset: '预收款冲抵',
  availableBalance: '可用余额',
  offsetAmount: '冲抵总额',
  distributeByRatio: '按比例拆分',
  voucherAndInvoice: '凭证 & 发票',
  totalOwed: '应收总额',
  totalPayment: '本次收款',
  totalOffset: '其中冲抵',
  cashPayment: '现金收款',
  confirmRegister: '确认登记收款',
  cancel: '取消',
  changeMerchant: '更换商户',
  changeMerchantConfirm: '更换商户将清空已选账单和冲抵信息，确定？',
  noMerchantSelected: '请先选择商户',
  noBillSelected: '请至少选择一个账单',
  noPaymentAmount: '本次收款金额和冲抵金额不能同时为0',
  overpaymentConfirm: '以下账单收款金额超过欠款，超出部分将记为预收款',
  registerSuccess: '收款登记成功',
  noPrepayment: '该商户无可用预收款',
},
```

- [ ] **Step 2: 在 en-US/payment.js 的 paymentMgmt 下新增对应英文**

```javascript
register: {
  title: 'Payment Registration',
  merchantSelect: 'Select Merchant',
  paymentDate: 'Payment Date',
  paymentMethod: 'Payment Method',
  bankReceiptNo: 'Bank Receipt No.',
  receiver: 'Receiver',
  remark: 'Remark',
  billDetail: 'Bill Details',
  selectBill: 'Select Bills',
  billNo: 'Bill No.',
  contractNo: 'Contract No.',
  period: 'Period',
  dueDate: 'Due Date',
  billAmount: 'Bill Amount',
  paidAmount: 'Paid',
  owedAmount: 'Outstanding',
  thisPayment: 'This Payment',
  lateFee: 'Late Fee',
  prepaymentOffset: 'Prepayment Offset',
  availableBalance: 'Available Balance',
  offsetAmount: 'Offset Amount',
  distributeByRatio: 'Distribute by Ratio',
  voucherAndInvoice: 'Vouchers & Invoices',
  totalOwed: 'Total Outstanding',
  totalPayment: 'Total Payment',
  totalOffset: 'Offset',
  cashPayment: 'Cash Payment',
  confirmRegister: 'Confirm Registration',
  cancel: 'Cancel',
  changeMerchant: 'Change Merchant',
  changeMerchantConfirm: 'Changing merchant will clear selected bills and offset. Continue?',
  noMerchantSelected: 'Please select a merchant first',
  noBillSelected: 'Please select at least one bill',
  noPaymentAmount: 'Payment amount and offset amount cannot both be 0',
  overpaymentConfirm: 'The following bills exceed the outstanding amount. Excess will be recorded as prepayment',
  registerSuccess: 'Payment registered successfully',
  noPrepayment: 'No available prepayment for this merchant',
},
```

- [ ] **Step 3: Commit**

```bash
git add frontend/src/locales/zh-CN/payment.js frontend/src/locales/en-US/payment.js
git commit -m "feat(i18n): add payment registration locale strings"
```

---

## Task 9: 前端路由 — 新增收款登记页面路由

**Files:**
- Modify: `frontend/src/router/index.js`

- [ ] **Step 1: 在 constantRoutes 数组中添加收款登记路由**

在 `bill/detail` 路由附近添加（与账单详情同级别的隐藏路由）：

```javascript
{
  path: '/payment/register',
  component: Layout,
  meta: { hidden: true },
  children: [
    {
      path: '',
      name: 'PaymentRegister',
      component: () => import('@/views/payment/register/index.vue'),
      meta: { title: '收款登记', hidden: true }
    }
  ]
},
```

- [ ] **Step 2: Commit**

```bash
git add frontend/src/router/index.js
git commit -m "feat(router): add payment register route"
```

---

## Task 10: 前端页面 — 收款登记主页面

**Files:**
- Create: `frontend/src/views/payment/register/index.vue`

这是最大的任务，基于原型 `docs/收款登记原型_v4.html` 实现完整的 Vue 3 + Element Plus 页面。

- [ ] **Step 1: 创建 `frontend/src/views/payment/register/` 目录**

Run: `mkdir -p frontend/src/views/payment/register`

- [ ] **Step 2: 实现 index.vue — template 部分**

页面结构按设计规格分为：
1. 页面头部（返回按钮 + 标题）
2. 区域1：商户选择 + 收款基本信息（4列 grid 表单）
3. 区域2：账单明细（el-table + 汇总栏）
4. 区域3：预收款冲抵（el-collapse 折叠）
5. 区域4：凭证 & 发票（el-collapse 折叠，只读）
6. 底部固定栏（金额汇总 + 确认按钮）
7. 账单选择 el-dialog 弹窗

关键实现要点（参考 `20-frontend-pitfalls.md` 规避清单）：
- Dialog 内 el-select 加 `:teleported="false"`
- 图标使用 Lucide Icons（`<Icon name="ArrowLeft" />`）
- ID 类型 prop 使用 `[String, Number]`
- 金额使用 `el-input-number` 或带格式化的 `el-input`

```vue
<template>
  <div class="payment-register-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-left">
        <el-button @click="$router.back()">
          <Icon name="ArrowLeft" :size="14" /> 返回
        </el-button>
        <h1 class="page-title">{{ t('paymentMgmt.register.title') }}</h1>
      </div>
    </div>

    <!-- 区域1: 收款信息 -->
    <el-card class="section-card">
      <template #header>
        <div class="card-head">
          <span class="card-head-title">
            <span class="card-icon">收</span>
            {{ t('paymentMgmt.register.title') }}
          </span>
        </div>
      </template>
      <el-form :model="form" label-position="top" class="form-grid">
        <el-form-item :label="t('paymentMgmt.register.merchantSelect')" required class="form-col">
          <el-select v-if="!merchantLocked" v-model="form.merchantId"
            filterable remote reserve-keyword :remote-method="searchMerchant"
            :placeholder="t('paymentMgmt.register.merchantSelect')"
            @change="onMerchantChange" style="width:100%">
            <el-option v-for="m in merchantOptions" :key="m.id" :label="m.label" :value="m.id" />
          </el-select>
          <div v-else class="merchant-locked">
            <Icon name="Lock" :size="14" />
            <span>{{ merchantName }}</span>
            <el-button link type="primary" @click="unlockMerchant">
              {{ t('paymentMgmt.register.changeMerchant') }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item :label="t('paymentMgmt.register.paymentDate')" required class="form-col">
          <el-date-picker v-model="form.paymentDate" type="date"
            value-format="YYYY-MM-DD" style="width:100%;" />
        </el-form-item>
        <el-form-item :label="t('paymentMgmt.register.paymentMethod')" class="form-col">
          <el-select v-model="form.paymentMethod" style="width:100%;">
            <el-option label="银行转账" value="BANK" />
            <el-option label="微信" value="WECHAT" />
            <el-option label="支付宝" value="ALIPAY" />
            <el-option label="现金" value="CASH" />
            <el-option label="支票" value="CHECK" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('paymentMgmt.register.bankReceiptNo')" class="form-col">
          <el-input v-model="form.bankReceiptNo" />
        </el-form-item>
        <el-form-item :label="t('paymentMgmt.register.receiver')" class="form-col">
          <el-input :model-value="currentUser" disabled />
        </el-form-item>
        <el-form-item :label="t('paymentMgmt.register.remark')" class="form-col span-2">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 区域2-6 的实现代码较长，实现时参考原型 v4 的交互逻辑 -->
    <!-- 核心要点：
      - 账单表格用 el-table，每行 thisPayment/lateFee 用 el-input-number
      - 汇总栏用 computed 实时计算
      - 冲抵区域用 el-collapse-item
      - 凭证/发票用 el-collapse-item + 只读卡片列表
      - 底部固定栏 position: sticky; bottom: 0
      - 账单选择弹窗用 el-dialog + el-table（多选）
    -->

    <!-- 剩余模板内容由实现者参照原型补完 -->
  </div>
</template>
```

- [ ] **Step 3: 实现 index.vue — script 部分**

核心响应式数据和方法：

```javascript
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { paymentVoucherApi } from '@/api/merchant/paymentVoucher'

// 核心状态
const form = reactive({
  merchantId: null, paymentDate: new Date().toISOString().slice(0,10),
  paymentMethod: 'BANK', bankReceiptNo: '', remark: ''
})
const merchantLocked = ref(false)
const merchantName = ref('')
const selectedBills = ref([])          // 已选账单列表
const prepaymentBalance = ref(0)       // 预收款余额
const offsetEnabled = ref(false)       // 冲抵开关
const offsetAmount = ref(0)            // 冲抵总额
const offsetDistribution = ref([])     // 冲抵分配明细
const billDialogVisible = ref(false)
const pendingBills = ref([])           // 可选账单列表

// 计算属性
const summaryOwed = computed(() => selectedBills.value.reduce((s, b) => s + (b.totalAmount - b.paidAmount), 0))
const summaryThisPayment = computed(() => selectedBills.value.reduce((s, b) => s + (b._thisPayment || 0), 0))
const summaryOffset = computed(() => offsetEnabled.value ? offsetAmount.value : 0)
const summaryTotal = computed(() => summaryThisPayment.value + summaryOffset.value)
const summaryCash = computed(() => summaryThisPayment.value)

// 方法：选择商户后加载数据
async function onMerchantChange(merchantId) { ... }
// 方法：打开账单选择弹窗
function openBillDialog() { ... }
// 方法：确认选择账单
function confirmBillSelect() { ... }
// 方法：按比例分配冲抵
function distributeOffset() { ... }
// 方法：提交
async function submitPayment() {
  // 校验 → 构造 DTO → 调用 batchRegisterPayment → 成功提示 → 跳转
}
```

- [ ] **Step 4: 实现 index.vue — style 部分**

使用 scoped + 项目 CSS 变量，布局参考原型 v4 的样式。

- [ ] **Step 5: 前端编译验证**

Run: `cd frontend && npx vite build --mode development`
Expected: 编译成功无错误

- [ ] **Step 6: Commit**

```bash
git add frontend/src/views/payment/register/index.vue
git commit -m "feat(ui): implement payment registration page"
```

---

## Task 11: 集成验证

- [ ] **Step 1: 后端完整编译**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`

- [ ] **Step 2: 前端完整编译**

Run: `cd frontend && npx vite build --mode development`

- [ ] **Step 3: 启动后端服务，用 curl 验证 API**

```bash
# 查询商户待收账单
curl -s http://localhost:9092/api/merchant/payment-plan/pending-by-merchant/1 \
  -H "Authorization: Bearer <token>" | head -200

# 查询预收款余额
curl -s http://localhost:9092/api/merchant/payment-plan/prepayment-balance/1 \
  -H "Authorization: Bearer <token>"
```

- [ ] **Step 4: 验证前端页面可访问**

浏览器访问 `http://localhost:5001/payment/register`，确认页面加载无报错。

- [ ] **Step 5: 最终 Commit**

```bash
git add -A
git commit -m "feat: complete payment registration feature integration"
```
