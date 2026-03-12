# 数电票开票系统实施计划

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标:** 实现基于百旺数电票接口的自动化开票系统，支持商户申请、财务开票、发票红冲、状态查询等完整流程。

**架构:** 后端采用策略模式抽象开票平台接口，百旺作为默认实现；前端分为商管后台（Vue 3）和商户小程序（UniApp）；通过工作流引擎实现账单审批，通过 NotificationHelper 发送通知。

**技术栈:** Spring Boot 3.2, MyBatis-Plus, Vue 3, Element Plus, UniApp, 百旺数电票 API

---

## 文件结构概览

```
backend/src/main/java/com/mallmanagesystem/
├── annotation/
│   └── Log.java (existing - 只读参考)
├── controller/
│   ├── BillApprovalController.java (new)
│   ├── BillConfirmController.java (new)
│   └── InvoiceController.java (new)
├── service/
│   ├── IBillApprovalService.java (new)
│   ├── IBillConfirmService.java (new)
│   ├── IInvoiceRequestService.java (new)
│   ├── IInvoiceRecordService.java (new)
│   └── impl/
│       ├── BillApprovalServiceImpl.java (new)
│       ├── BillConfirmServiceImpl.java (new)
│       ├── InvoiceRequestServiceImpl.java (new)
│       └── InvoiceRecordServiceImpl.java (new)
├── mapper/
│   ├── BillInvoiceRequestMapper.java (new)
│   └── BillInvoiceRecordMapper.java (new)
├── entity/
│   ├── ContractPaymentPlan.java (modify - add fields)
│   ├── Merchant.java (modify - add fields)
│   ├── BillInvoiceRequest.java (new)
│   ├── BillInvoiceRequestItem.java (new)
│   └── BillInvoiceRecord.java (new)
├── invoice/
│   ├── InvoicePlatformService.java (new - interface)
│   ├── InvoicePlatformRouter.java (new)
│   ├── command/
│   │   ├── InvoiceIssueCommand.java (new)
│   │   ├── RedFlushCommand.java (new)
│   │   └── DeliverCommand.java (new)
│   ├── result/
│   │   └── InvoiceResult.java (new)
│   └── baiwang/
│       ├── BaiwangInvoiceServiceImpl.java (new)
│       ├── BaiwangSignUtil.java (new)
│       └── BaiwangHttpClient.java (new)
├── workflow/
│   └── handler/
│       └── BillWorkflowCallback.java (new)
└── notification/
    └── NotificationTemplateRegistry.java (modify - add templates)

frontend/src/views/payment/
├── bill/
│   ├── index.vue (modify - 实现功能)
│   └── components/
│       ├── BillApprovalDialog.vue (new)
│       ├── InvoiceIssueDialog.vue (new)
│       └── RedFlushDialog.vue (new)
└── invoice/
    └── index.vue (new)

miniprogram/src/pages/
├── bill/
│   ├── list.vue (modify - 添加确认功能)
│   ├── detail.vue (modify - 添加进度条)
│   └── components/
│       ├── BillConfirmDialog.vue (new)
│       └── InvoiceApplyDialog.vue (new)
└── invoice/
    └── list.vue (new)

database/sql/
├── 98_invoice_payment_plan_enhancement.sql (new)
├── 99_merchant_invoice_info_enhancement.sql (new)
└── 100_invoice_tables.sql (new)
```

---

## Chunk 1: 数据库表创建与 Entity 类

### Task 1.1: 创建数据库迁移脚本

**Files:**
- Create: `database/sql/98_invoice_payment_plan_enhancement.sql`
- Create: `database/sql/99_merchant_invoice_info_enhancement.sql`
- Create: `database/sql/100_invoice_tables.sql`

- [ ] **Step 1: 创建账单表扩展 SQL**

```sql
-- database/sql/98_invoice_payment_plan_enhancement.sql
-- =============================================
-- 账单表开票字段扩展
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 为账单表新增开票相关字段
ALTER TABLE contract_payment_plan
  ADD COLUMN merchant_confirmed_time DATETIME COMMENT '商户确认时间',
  ADD COLUMN invoice_status VARCHAR(20) DEFAULT 'NONE' COMMENT '开票状态: NONE/APPLIED/INVOICING/INVOICED/FAILED/RED_FLUSHED';

-- 状态枚举说明
-- status 新增枚举值: REVIEWING-审核中, MERCHANT_CONFIRMED-商户已确认
-- invoice_status 枚举值: NONE-未申请, APPLIED-已申请, INVOICING-开票中, INVOICED-已开票, FAILED-开票失败, RED_FLUSHED-已红冲

-- 添加索引
ALTER TABLE contract_payment_plan
  ADD INDEX idx_invoice_status (invoice_status);
```

- [ ] **Step 2: 创建商户表开票信息扩展 SQL**

```sql
-- database/sql/99_merchant_invoice_info_enhancement.sql
-- =============================================
-- 商户表开票信息扩展
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 为商户表新增开票信息字段
ALTER TABLE merchant
  ADD COLUMN invoice_title_type TINYINT DEFAULT 1 COMMENT '开票抬头类型: 1=企业 2=个人',
  ADD COLUMN invoice_title_name VARCHAR(100) COMMENT '开票抬头名称',
  ADD COLUMN invoice_tax_no VARCHAR(30) COMMENT '税号',
  ADD COLUMN invoice_phone VARCHAR(20) COMMENT '开票联系电话',
  ADD COLUMN invoice_email VARCHAR(100) COMMENT '开票接收邮箱',
  ADD COLUMN invoice_open_id VARCHAR(100) COMMENT '微信OpenId（用于微信卡包交付）';
```

- [ ] **Step 3: 创建开票相关表 SQL**

```sql
-- database/sql/100_invoice_tables.sql
-- =============================================
-- 数电票开票系统表
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 1. 开票申请表
CREATE TABLE IF NOT EXISTS bill_invoice_request (
  id              BIGINT NOT NULL COMMENT '雪花ID',
  request_no      VARCHAR(32) NOT NULL UNIQUE COMMENT '申请编号',
  merchant_id     BIGINT NOT NULL COMMENT '商户ID',
  merchant_name   VARCHAR(100) COMMENT '商户名称（冗余）',

  -- 开票抬头信息（从商户档案快照）
  title_type      TINYINT COMMENT '1=企业 2=个人',
  buyer_name      VARCHAR(100) NOT NULL COMMENT '开票抬头',
  buyer_tax_no    VARCHAR(30) COMMENT '税号',
  buyer_phone     VARCHAR(20) COMMENT '电话',
  buyer_email     VARCHAR(100) COMMENT '邮箱',

  -- 交付方式
  deliver_type    VARCHAR(10) COMMENT '1=微信卡包 2=邮箱 1,2=两者',
  buyer_open_id   VARCHAR(100) COMMENT '微信OpenId',

  -- 金额汇总
  total_amount    DECIMAL(12,2) NOT NULL COMMENT '申请开票总金额',

  -- 状态
  status          VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/DONE/FAILED',
  remark          VARCHAR(500) COMMENT '备注',

  -- 通用字段
  create_by       VARCHAR(50) COMMENT '创建者',
  create_time     DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(50) COMMENT '更新者',
  update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted         TINYINT DEFAULT 0 COMMENT '删除标志',

  PRIMARY KEY (id),
  INDEX idx_merchant (merchant_id),
  INDEX idx_status (status),
  INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请表';

-- 2. 申请-账单关联表
CREATE TABLE IF NOT EXISTS bill_invoice_request_item (
  id          BIGINT NOT NULL COMMENT '雪花ID',
  request_id  BIGINT NOT NULL COMMENT '申请ID',
  bill_id     BIGINT NOT NULL COMMENT '账单ID',
  bill_no     VARCHAR(32) COMMENT '账单编号（冗余）',
  amount      DECIMAL(12,2) COMMENT '该账单开票金额',

  PRIMARY KEY (id),
  UNIQUE KEY uk_bill (bill_id),
  INDEX idx_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请明细表';

-- 3. 发票记录表
CREATE TABLE IF NOT EXISTS bill_invoice_record (
  id                  BIGINT NOT NULL COMMENT '雪花ID',
  record_no           VARCHAR(32) NOT NULL UNIQUE COMMENT '发票记录编号',
  request_id          BIGINT NOT NULL COMMENT '关联申请ID',

  -- 平台信息（多平台扩展核心）
  platform            VARCHAR(20) DEFAULT 'BAIWANG' COMMENT '开票平台: BAIWANG/...',
  platform_bill_no    VARCHAR(64) COMMENT '传给平台的业务单号（billNo）',
  platform_request_id VARCHAR(64) COMMENT '平台返回的requestId（排查用）',

  -- 发票信息
  invoice_type        VARCHAR(10) COMMENT '1=数电普票 2=数电专票',
  invoice_no          VARCHAR(50) COMMENT '发票号码',
  invoice_date        DATETIME COMMENT '开票日期',
  invoice_amount      DECIMAL(12,2) COMMENT '发票金额',
  pdf_url             VARCHAR(500) COMMENT '发票PDF地址',
  qr_code             VARCHAR(500) COMMENT '查验二维码',

  -- 红冲
  status              VARCHAR(20) DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RED_FLUSHED',
  red_flush_reason    VARCHAR(200) COMMENT '红冲原因',
  red_flush_time      DATETIME COMMENT '红冲时间',
  red_flush_by        VARCHAR(50) COMMENT '红冲操作人',
  original_record_id  BIGINT COMMENT '被红冲的原发票记录ID',

  -- 通用字段
  create_by           VARCHAR(50) COMMENT '创建者',
  create_time         DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by           VARCHAR(50) COMMENT '更新者',
  update_time         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted             TINYINT DEFAULT 0 COMMENT '删除标志',

  PRIMARY KEY (id),
  INDEX idx_request (request_id),
  INDEX idx_invoice_no (invoice_no),
  INDEX idx_platform (platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票记录表';

-- 4. 账单审批流程定义（两级：营运经理 → 财务经理）
INSERT INTO wf_business_type (type_code, type_name, description, deleted)
VALUES ('BILL', '账单审批', '账单审批流程', 0)
ON DUPLICATE KEY UPDATE type_name = '账单审批';

-- 流程定义
INSERT INTO wf_process_definition (definition_key, definition_name, description, version, deleted)
VALUES ('BILL', '账单审批流程', '账单需要经过营运经理和财务经理两级审批', 1, 0)
ON DUPLICATE KEY UPDATE definition_name = '账单审批流程';

-- 流程节点配置
INSERT INTO wf_node_config (process_key, node_key, node_name, node_type, sort_order, assignee_type, assignee_value, deleted)
VALUES
  ('BILL', 'operation_review', '营运经理审核', 'APPROVAL', 1, 'ROLE', 'operation_manager', 0),
  ('BILL', 'finance_review', '财务经理审核', 'APPROVAL', 2, 'ROLE', 'finance_manager', 0)
ON DUPLICATE KEY UPDATE node_name = VALUES(node_name);
```

- [ ] **Step 4: 执行数据库迁移**

```bash
cd D:/Rebuild4PR/backend
mysql -u root -p mall_manage_system < ../../database/sql/98_invoice_payment_plan_enhancement.sql
mysql -u root -p mall_manage_system < ../../database/sql/99_merchant_invoice_info_enhancement.sql
mysql -u root -p mall_manage_system < ../../database/sql/100_invoice_tables.sql
```

Expected: 所有表和字段创建成功，无错误

- [ ] **Step 5: 验证表结构**

```bash
mysql -u root -p mall_manage_system -e "DESCRIBE contract_payment_plan;"
mysql -u root -p mall_manage_system -e "DESCRIBE merchant;"
mysql -u root -p mall_manage_system -e "SHOW TABLES LIKE 'bill_invoice%';"
```

Expected: 新字段显示正常，新表存在

- [ ] **Step 6: 提交**

```bash
git add database/sql/
git commit -m "feat(invoice): 创建开票系统数据库表"
```

---

### Task 1.2: 创建开票申请相关 Entity 类

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequest.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRequestItem.java`
- Create: `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRecord.java`

- [ ] **Step 1: 创建 BillInvoiceRequest Entity**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 开票申请实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_request")
public class BillInvoiceRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("request_no")
    private String requestNo;

    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    @TableField("merchant_name")
    private String merchantName;

    @TableField("title_type")
    private Integer titleType;

    @TableField("buyer_name")
    private String buyerName;

    @TableField("buyer_tax_no")
    private String buyerTaxNo;

    @TableField("buyer_phone")
    private String buyerPhone;

    @TableField("buyer_email")
    private String buyerEmail;

    @TableField("deliver_type")
    private String deliverType;

    @TableField("buyer_open_id")
    private String buyerOpenId;

    @TableField("total_amount")
    private BigDecimal totalAmount;

    @TableField("status")
    private String status;

    @TableField("remark")
    private String remark;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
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

- [ ] **Step 2: 创建 BillInvoiceRequestItem Entity**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票申请明细实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_request_item")
public class BillInvoiceRequestItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("request_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestId;

    @TableField("bill_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long billId;

    @TableField("bill_no")
    private String billNo;

    @TableField("amount")
    private BigDecimal amount;
}
```

- [ ] **Step 3: 创建 BillInvoiceRecord Entity**

```java
package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 发票记录实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("bill_invoice_record")
public class BillInvoiceRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("record_no")
    private String recordNo;

    @TableField("request_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long requestId;

    @TableField("platform")
    private String platform;

    @TableField("platform_bill_no")
    private String platformBillNo;

    @TableField("platform_request_id")
    private String platformRequestId;

    @TableField("invoice_type")
    private String invoiceType;

    @TableField("invoice_no")
    private String invoiceNo;

    @TableField("invoice_date")
    private LocalDateTime invoiceDate;

    @TableField("invoice_amount")
    private BigDecimal invoiceAmount;

    @TableField("pdf_url")
    private String pdfUrl;

    @TableField("qr_code")
    private String qrCode;

    @TableField("status")
    private String status;

    @TableField("red_flush_reason")
    private String redFlushReason;

    @TableField("red_flush_time")
    private LocalDateTime redFlushTime;

    @TableField("red_flush_by")
    private String redFlushBy;

    @TableField("original_record_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long originalRecordId;

    @TableField(value = "deleted", fill = FieldFill.INSERT)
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

- [ ] **Step 4: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/
git commit -m "feat(invoice): 添加开票相关Entity类"
```

---

### Task 1.3: 扩展现有 Entity 类

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/ContractPaymentPlan.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/Merchant.java`

- [ ] **Step 1: 扩展 ContractPaymentPlan Entity**

```java
// 在 ContractPaymentPlan.java 中添加以下字段（在 @TableName 注解后添加）

/**
 * 商户确认时间
 */
@TableField("merchant_confirmed_time")
private LocalDateTime merchantConfirmedTime;

/**
 * 开票状态: NONE/APPLIED/INVOICING/INVOICED/FAILED/RED_FLUSHED
 */
@TableField("invoice_status")
private String invoiceStatus;
```

- [ ] **Step 2: 扩展 Merchant Entity**

```java
// 在 Merchant.java 中添加以下字段（在类的字段区域末尾添加）

/**
 * 开票抬头类型: 1=企业 2=个人
 */
@TableField("invoice_title_type")
private Integer invoiceTitleType;

/**
 * 开票抬头名称
 */
@TableField("invoice_title_name")
private String invoiceTitleName;

/**
 * 税号
 */
@TableField("invoice_tax_no")
private String invoiceTaxNo;

/**
 * 开票联系电话
 */
@TableField("invoice_phone")
private String invoicePhone;

/**
 * 开票接收邮箱
 */
@TableField("invoice_email")
private String invoiceEmail;

/**
 * 微信OpenId（用于微信卡包交付）
 */
@TableField("invoice_open_id")
private String invoiceOpenId;
```

- [ ] **Step 3: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/
git commit -m "feat(invoice): 扩展ContractPaymentPlan和Merchant实体类"
```

---

### Task 1.4: 创建 Mapper 接口

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/BillInvoiceRequestMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/mapper/BillInvoiceRecordMapper.java`
- Create: `backend/src/main/resources/mapper/BillInvoiceRequestMapper.xml`
- Create: `backend/src/main/resources/mapper/BillInvoiceRecordMapper.xml`

- [ ] **Step 1: 创建 BillInvoiceRequestMapper 接口**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BillInvoiceRequest;
import org.apache.ibatis.annotations.Mapper;

/**
 * 开票申请 Mapper
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Mapper
public interface BillInvoiceRequestMapper extends BaseMapper<BillInvoiceRequest> {
}
```

- [ ] **Step 2: 创建 BillInvoiceRecordMapper 接口**

```java
package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 发票记录 Mapper
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Mapper
public interface BillInvoiceRecordMapper extends BaseMapper<BillInvoiceRecord> {
}
```

- [ ] **Step 3: 创建 BillInvoiceRequestMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.BillInvoiceRequestMapper">
</mapper>
```

- [ ] **Step 4: 创建 BillInvoiceRecordMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.mapper.BillInvoiceRecordMapper">
</mapper>
```

- [ ] **Step 5: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 6: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/mapper/ backend/src/main/resources/mapper/
git commit -m "feat(invoice): 添加开票相关Mapper接口"
```

---

**Chunk 1 完成！** 数据库表、Entity 类和 Mapper 接口已创建。准备进入 Chunk 2: 开票平台抽象层与百旺实现。

---

## Chunk 2: 开票平台抽象层与百旺实现

### Task 2.1: 创建开票平台接口定义

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/InvoicePlatformService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/command/InvoiceIssueCommand.java`
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/command/RedFlushCommand.java`
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/command/DeliverCommand.java`
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/result/InvoiceResult.java`

- [ ] **Step 1: 创建 InvoiceResult 统一返回类**

```java
package com.mallmanagesystem.invoice.result;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 开票平台统一返回结果
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class InvoiceResult {

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 发票号码
     */
    private String invoiceNo;

    /**
     * 发票日期
     */
    private String invoiceDate;

    /**
     * 发票金额
     */
    private BigDecimal invoiceAmount;

    /**
     * PDF地址
     */
    private String pdfUrl;

    /**
     * 查验二维码
     */
    private String qrCode;

    /**
     * 平台返回的原始数据
     */
    private Map<String, Object> rawData;

    /**
     * 平台请求ID（用于排查）
     */
    private String platformRequestId;

    public static InvoiceResult success(String invoiceNo, String platformRequestId) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setInvoiceNo(invoiceNo);
        result.setPlatformRequestId(platformRequestId);
        return result;
    }

    public static InvoiceResult failed(String errorCode, String errorMessage) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(false);
        result.setErrorCode(errorCode);
        result.setErrorMessage(errorMessage);
        return result;
    }

    public static InvoiceResult failed(String errorMessage) {
        return failed("UNKNOWN", errorMessage);
    }
}
```

- [ ] **Step 2: 创建开票指令 Command**

```java
package com.mallmanagesystem.invoice.command;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 开票指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class InvoiceIssueCommand {

    /**
     * 业务单号（需唯一）
     */
    private String billNo;

    /**
     * 发票类型: 1=数电普票, 2=数电专票
     */
    private String invoiceType;

    /**
     * 抬头类型: 1=企业, 2=个人, 3=机关事业单位
     */
    private String titleType;

    /**
     * 购方名称
     */
    private String buyerName;

    /**
     * 购方税号
     */
    private String buyerTaxNo;

    /**
     * 购方电话
     */
    private String buyerPhone;

    /**
     * 购方邮箱
     */
    private String buyerEmail;

    /**
     * 交付方式: 1=微信卡包, 2=邮箱, 可逗号分隔
     */
    private String deliverType;

    /**
     * 微信OpenId
     */
    private String buyerOpenId;

    /**
     * 价税合计
     */
    private BigDecimal totalAmount;

    /**
     * 备注
     */
    private String remark;

    /**
     * 商品明细列表
     */
    private List<InvoiceItem> items;

    /**
     * 平台扩展参数
     */
    private Map<String, Object> extra;

    @Data
    public static class InvoiceItem {
        /**
         * 商品名称
         */
        private String goodsName;

        /**
         * 税收分类编码
         */
        private String taxClassifyCode;

        /**
         * 单位
         */
        private String unit;

        /**
         * 数量
         */
        private BigDecimal quantity;

        /**
         * 不含税单价
         */
        private BigDecimal unitPrice;

        /**
         * 不含税金额
         */
        private BigDecimal amount;

        /**
         * 税率
         */
        private BigDecimal taxRate;

        /**
         * 税额
         */
        private BigDecimal taxAmount;
    }
}
```

- [ ] **Step 3: 创建红冲指令 Command**

```java
package com.mallmanagesystem.invoice.command;

import lombok.Data;

/**
 * 红冲指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class RedFlushCommand {

    /**
     * 原发票号码
     */
    private String originalInvoiceNo;

    /**
     * 红冲原因
     */
    private String reason;

    /**
     * 业务单号（需唯一）
     */
    private String billNo;
}
```

- [ ] **Step 4: 创建补交付指令 Command**

```java
package com.mallmanagesystem.invoice.command;

import lombok.Data;

/**
 * 补交付指令
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class DeliverCommand {

    /**
     * 发票号码
     */
    private String invoiceNo;

    /**
     * 交付方式: 1=微信卡包, 2=邮箱
     */
    private String deliverType;

    /**
     * 购方邮箱（deliverType=2时必填）
     */
    private String buyerEmail;

    /**
     * 微信OpenId（deliverType=1时必填）
     */
    private String buyerOpenId;
}
```

- [ ] **Step 5: 创建开票平台服务接口**

```java
package com.mallmanagesystem.invoice;

import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;

/**
 * 开票平台服务接口
 * <p>
 * 所有开票平台必须实现此接口。策略模式核心抽象。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface InvoicePlatformService {

    /**
     * 获取平台代码
     *
     * @return 平台代码，如 BAIWANG、AISINO 等
     */
    String getPlatformCode();

    /**
     * 开具发票
     *
     * @param command 开票指令
     * @return 开票结果
     */
    InvoiceResult issue(InvoiceIssueCommand command);

    /**
     * 红冲发票
     *
     * @param command 红冲指令
     * @return 红冲结果
     */
    InvoiceResult redFlush(RedFlushCommand command);

    /**
     * 查询发票状态
     *
     * @param billNo   业务单号
     * @param invoiceNo 发票号码（二选一）
     * @param queryType 查询类型: 1=按发票号, 2=按订单号
     * @return 查询结果
     */
    InvoiceResult query(String billNo, String invoiceNo, String queryType);

    /**
     * 补推发票
     *
     * @param command 补交付指令
     */
    void deliver(DeliverCommand command);
}
```

- [ ] **Step 6: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 7: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/invoice/
git commit -m "feat(invoice): 创建开票平台抽象层接口"
```

---

### Task 2.2: 实现百旺签名工具类

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangSignUtil.java`

- [ ] **Step 1: 创建百旺签名工具类**

```java
package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.crypto.digest.Digester;
import cn.hutool.core.util.StrUtil;

import java.nio.charset.StandardCharsets;

/**
 * 百旺签名工具类
 * <p>
 * 签名规则：SHA256(AppSecret + Nonce + Timestamp + RequestBody + Key)
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public class BaiwangSignUtil {

    /**
     * 生成签名
     *
     * @param appSecret  应用密钥
     * @param nonce      随机字符串
     * @param timestamp  时间戳（秒）
     * @param requestBody 请求体JSON字符串（无空格、无换行）
     * @param key        密钥
     * @return 大写签名值
     */
    public static String sign(String appSecret, String nonce, String timestamp, String requestBody, String key) {
        String raw = StrUtil.format("{}{}{}{}{}", appSecret, nonce, timestamp, requestBody, key);
        Digester digester = new Digester("SHA-256");
        return digester.digestHex(raw.getBytes(StandardCharsets.UTF_8)).toUpperCase();
    }

    /**
     * 生成32位随机字符串
     *
     * @return 随机字符串
     */
    public static String generateNonce() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder nonce = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < 32; i++) {
            nonce.append(chars.charAt(random.nextInt(chars.length())));
        }
        return nonce.toString();
    }

    /**
     * 生成秒级时间戳
     *
     * @return 时间戳字符串
     */
    public static String getTimestamp() {
        return String.valueOf(System.currentTimeMillis() / 1000);
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangSignUtil.java
git commit -m "feat(invoice): 添加百旺签名工具类"
```

---

### Task 2.3: 实现百旺 HTTP 客户端

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangHttpClient.java`

- [ ] **Step 1: 创建百旺 HTTP 客户端**

```java
package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 百旺 HTTP 客户端
 * <p>
 * 封装百旺接口调用，包含签名生成、请求头构造、重试逻辑
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class BaiwangHttpClient {

    @Value("${invoice.baiwang.baseUrl}")
    private String baseUrl;

    @Value("${invoice.baiwang.appId}")
    private String appId;

    @Value("${invoice.baiwang.appSecret}")
    private String appSecret;

    @Value("${invoice.baiwang.key}")
    private String key;

    private static final int TIMEOUT = 30000; // 30秒超时
    private static final int MAX_RETRIES = 3; // 最大重试次数

    /**
     * 发送 POST 请求到百旺接口
     *
     * @param apiPath   接口路径，如 /v3/invoice/issue
     * @param requestBody 请求体 JSON 字符串
     * @return 响应 JSON 字符串
     */
    public String post(String apiPath, String requestBody) {
        String url = baseUrl + apiPath;
        String timestamp = BaiwangSignUtil.getTimestamp();
        String nonce = BaiwangSignUtil.generateNonce();
        String sign = BaiwangSignUtil.sign(appSecret, nonce, timestamp, requestBody, key);

        // 构造请求头
        Map<String, String> headers = new HashMap<>();
        headers.put("AppId", appId);
        headers.put("Timestamp", timestamp);
        headers.put("Nonce", nonce);
        headers.put("Sign", sign);
        headers.put("Version", "v3");
        headers.put("Content-Type", "application/json;charset=UTF-8");

        // 重试逻辑
        Exception lastException = null;
        for (int i = 0; i < MAX_RETRIES; i++) {
            try {
                log.info("百旺接口请求: {} (尝试 {}/{})", url, i + 1, MAX_RETRIES);

                HttpResponse response = HttpRequest.post(url)
                        .addHeaders(headers)
                        .body(requestBody)
                        .timeout(TIMEOUT)
                        .execute();

                String responseBody = response.body();
                log.info("百旺接口响应: {}", responseBody);

                return responseBody;
            } catch (Exception e) {
                lastException = e;
                log.warn("百旺接口请求失败 (尝试 {}/{}): {}", i + 1, MAX_RETRIES, e.getMessage());

                if (i < MAX_RETRIES - 1) {
                    try {
                        Thread.sleep(10000); // 等待10秒后重试
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        log.error("百旺接口请求失败，已重试{}次", MAX_RETRIES, lastException);
        throw new RuntimeException("百旺接口请求失败: " + lastException.getMessage(), lastException);
    }

    /**
     * 发送 GET 请求到百旺接口
     *
     * @param apiPath 接口路径
     * @param params  查询参数
     * @return 响应 JSON 字符串
     */
    public String get(String apiPath, Map<String, Object> params) {
        String url = baseUrl + apiPath;
        String timestamp = BaiwangSignUtil.getTimestamp();
        String nonce = BaiwangSignUtil.generateNonce();
        String requestBody = JSONUtil.toJsonStr(params); // GET 请求签名也需要 requestBody
        String sign = BaiwangSignUtil.sign(appSecret, nonce, timestamp, requestBody, key);

        Map<String, String> headers = new HashMap<>();
        headers.put("AppId", appId);
        headers.put("Timestamp", timestamp);
        headers.put("Nonce", nonce);
        headers.put("Sign", sign);
        headers.put("Version", "v3");

        try {
            log.info("百旺接口GET请求: {}", url);

            HttpResponse response = HttpRequest.get(url)
                    .addHeaders(headers)
                    .form(params)
                    .timeout(TIMEOUT)
                    .execute();

            return response.body();
        } catch (Exception e) {
            log.error("百旺接口GET请求失败", e);
            throw new RuntimeException("百旺接口GET请求失败: " + e.getMessage(), e);
        }
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangHttpClient.java
git commit -m "feat(invoice): 添加百旺HTTP客户端"
```

---

### Task 2.4: 实现百旺开票服务

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangInvoiceServiceImpl.java`

- [ ] **Step 1: 创建百旺开票服务实现类**

```java
package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.mallmanagesystem.invoice.InvoicePlatformService;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 百旺开票服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BaiwangInvoiceServiceImpl implements InvoicePlatformService {

    private final BaiwangHttpClient httpClient;

    public BaiwangInvoiceServiceImpl(BaiwangHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public String getPlatformCode() {
        return "BAIWANG";
    }

    @Override
    public InvoiceResult issue(InvoiceIssueCommand command) {
        try {
            // 构造请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("invoiceType", command.getInvoiceType());
            requestBody.put("titleType", command.getTitleType());
            requestBody.put("buyerName", command.getBuyerName());
            requestBody.put("buyerTaxNo", command.getBuyerTaxNo());
            requestBody.put("buyerPhone", command.getBuyerPhone());
            requestBody.put("buyerEmail", command.getBuyerEmail());
            requestBody.put("totalAmount", command.getTotalAmount());
            requestBody.put("deliverType", command.getDeliverType().split(","));
            requestBody.put("billNo", command.getBillNo());
            requestBody.put("remark", command.getRemark());

            // 构造商品明细
            requestBody.put("detailList", command.getItems());

            String requestBodyStr = JSONUtil.toJsonStr(requestBody);

            // 调用百旺接口
            String response = httpClient.post("/v3/invoice/issue", requestBodyStr);
            JSONObject jsonResponse = JSONUtil.parseObj(response);

            // 解析响应
            String success = jsonResponse.getStr("success");
            if ("true".equals(success)) {
                JSONObject data = jsonResponse.getJSONObject("data");
                InvoiceResult result = InvoiceResult.success(
                        data.getStr("invoiceNo"),
                        data.getStr("requestId")
                );
                result.setInvoiceDate(data.getStr("invoiceDate"));
                result.setInvoiceAmount(data.getBigDecimal("invoiceAmount"));
                result.setPdfUrl(data.getStr("pdfUrl"));
                result.setQrCode(data.getStr("qrCode"));
                return result;
            } else {
                String code = jsonResponse.getStr("code");
                String message = jsonResponse.getStr("message");
                return InvoiceResult.failed(code, message);
            }
        } catch (Exception e) {
            log.error("百旺开票失败", e);
            return InvoiceResult.failed("开票失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult redFlush(RedFlushCommand command) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("originalInvoiceNo", command.getOriginalInvoiceNo());
            requestBody.put("redFlushReason", command.getReason());
            requestBody.put("billNo", command.getBillNo());

            String response = httpClient.post("/v3/invoice/redFlush", JSONUtil.toJsonStr(requestBody));
            JSONObject jsonResponse = JSONUtil.parseObj(response);

            if ("true".equals(jsonResponse.getStr("success"))) {
                return InvoiceResult.success(command.getOriginalInvoiceNo(), null);
            } else {
                return InvoiceResult.failed(
                        jsonResponse.getStr("code"),
                        jsonResponse.getStr("message")
                );
            }
        } catch (Exception e) {
            log.error("百旺红冲失败", e);
            return InvoiceResult.failed("红冲失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult query(String billNo, String invoiceNo, String queryType) {
        try {
            Map<String, Object> params = new HashMap<>();
            if ("1".equals(queryType)) {
                params.put("invoiceNo", invoiceNo);
            } else {
                params.put("billNo", billNo);
            }
            params.put("queryType", queryType);

            String response = httpClient.get("/v3/invoice/query", params);
            JSONObject jsonResponse = JSONUtil.parseObj(response);

            if ("true".equals(jsonResponse.getStr("success"))) {
                JSONObject data = jsonResponse.getJSONObject("data");
                InvoiceResult result = InvoiceResult.success(
                        data.getStr("invoiceNo"),
                        data.getStr("requestId")
                );
                result.setInvoiceDate(data.getStr("invoiceDate"));
                result.setInvoiceAmount(data.getBigDecimal("invoiceAmount"));
                return result;
            } else {
                return InvoiceResult.failed(
                        jsonResponse.getStr("code"),
                        jsonResponse.getStr("message")
                );
            }
        } catch (Exception e) {
            log.error("百旺查询失败", e);
            return InvoiceResult.failed("查询失败: " + e.getMessage());
        }
    }

    @Override
    public void deliver(DeliverCommand command) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("invoiceNo", command.getInvoiceNo());
            requestBody.put("deliverType", command.getDeliverType());
            if ("2".equals(command.getDeliverType())) {
                requestBody.put("buyerEmail", command.getBuyerEmail());
            } else if ("1".equals(command.getDeliverType())) {
                requestBody.put("buyerOpenId", command.getBuyerOpenId());
            }

            httpClient.post("/v3/invoice/deliver", JSONUtil.toJsonStr(requestBody));
            log.info("补交付成功: 发票号={}, 交付方式={}", command.getInvoiceNo(), command.getDeliverType());
        } catch (Exception e) {
            log.error("补交付失败", e);
            throw new RuntimeException("补交付失败: " + e.getMessage(), e);
        }
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/invoice/baiwang/BaiwangInvoiceServiceImpl.java
git commit -m "feat(invoice): 实现百旺开票服务"
```

---

### Task 2.5: 创建平台路由器

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/invoice/InvoicePlatformRouter.java`

- [ ] **Step 1: 创建平台路由器**

```java
package com.mallmanagesystem.invoice;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开票平台路由器
 * <p>
 * 根据系统配置路由到具体的开票平台实现。支持运行时切换平台。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class InvoicePlatformRouter {

    private final Map<String, InvoicePlatformService> platformMap;
    private final com.mallmanagesystem.service.ISysConfigService configService;

    public InvoicePlatformRouter(
            List<InvoicePlatformService> services,
            com.mallmanagesystem.service.ISysConfigService configService) {
        this.configService = configService;
        this.platformMap = services.stream()
                .collect(Collectors.toMap(
                        InvoicePlatformService::getPlatformCode,
                        Function.identity()
                ));
        log.info("开票平台路由器初始化完成，已注册平台: {}", platformMap.keySet());
    }

    /**
     * 获取当前激活的开票平台
     *
     * @return 开票平台服务
     */
    public InvoicePlatformService getActivePlatform() {
        String platform = configService.selectConfigByKey("invoice.platform");
        if (platform == null || platform.trim().isEmpty()) {
            platform = "BAIWANG"; // 默认使用百旺
        }

        InvoicePlatformService service = platformMap.get(platform);
        if (service == null) {
            throw new RuntimeException("未配置开票平台: " + platform + "，可用平台: " + platformMap.keySet());
        }

        log.debug("使用开票平台: {}", platform);
        return service;
    }

    /**
     * 获取指定平台的服务（用于特殊场景）
     *
     * @param platformCode 平台代码
     * @return 开票平台服务
     */
    public InvoicePlatformService getPlatform(String platformCode) {
        InvoicePlatformService service = platformMap.get(platformCode);
        if (service == null) {
            throw new RuntimeException("平台不存在: " + platformCode);
        }
        return service;
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/invoice/InvoicePlatformRouter.java
git commit -m "feat(invoice): 创建开票平台路由器"
```

---

**Chunk 2 完成！** 开票平台抽象层与百旺实现已创建。准备进入 Chunk 3: 账单审批与确认服务。

---

## Chunk 3: 账单审批与确认服务

### Task 3.1: 创建账单审批工作流回调

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/workflow/handler/BillWorkflowCallback.java`

- [ ] **Step 1: 创建账单工作流回调类**

```java
package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.notification.NotificationHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 账单工作流回调
 * <p>
 * 处理账单审批流程中的状态变更和通知发送
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class BillWorkflowCallback implements WorkflowBusinessCallback {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    public void onProcessStart(String businessType, Long businessId, String processInstanceId) {
        log.info("账单审批流程开始: businessId={}, processInstanceId={}", businessId, processInstanceId);

        // 更新账单状态为审核中
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("REVIEWING");
        paymentPlanMapper.updateById(plan);
    }

    @Override
    public void onApproved(String businessType, Long businessId, String processInstanceId) {
        log.info("账单审批通过: businessId={}", businessId);

        // 更新账单状态为已确认
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("CONFIRMED");
        paymentPlanMapper.updateById(plan);

        // 获取账单信息用于通知
        ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
        if (bill != null) {
            // 通知商户账单已确认，可以确认
            notificationHelper.notify("BILL_READY_FOR_CONFIRM", businessId, bill.getBillNo());
        }
    }

    @Override
    public void onRejected(String businessType, Long businessId, String processInstanceId, String comment) {
        log.info("账单审批驳回: businessId={}, comment={}", businessId, comment);

        // 更新账单状态退回待审核
        ContractPaymentPlan plan = new ContractPaymentPlan();
        plan.setId(businessId);
        plan.setStatus("PENDING");
        paymentPlanMapper.updateById(plan);

        // 通知提交人账单被驳回
        ContractPaymentPlan bill = paymentPlanMapper.selectById(businessId);
        if (bill != null && bill.getCreateBy() != null) {
            notificationHelper.notifyUsers("BILL_REJECTED",
                    List.of(bill.getCreateBy()),
                    businessId,
                    bill.getBillNo());
        }
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/workflow/handler/BillWorkflowCallback.java
git commit -m "feat(invoice): 添加账单审批工作流回调"
```

---

### Task 3.2: 创建账单审批 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IBillApprovalService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/BillApprovalServiceImpl.java`

- [ ] **Step 1: 创建账单审批 Service 接口**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.util.Result;

/**
 * 账单审批服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IBillApprovalService {

    /**
     * 提交账单审批
     *
     * @param billIds 账单ID列表
     * @return 提交结果
     */
    Result<Void> submitForApproval(java.util.List<Long> billIds);

    /**
     * 获取审批历史
     *
     * @param billId 账单ID
     * @return 审批历史记录
     */
    Result<java.util.List<java.util.Map<String, Object>>> getApprovalHistory(Long billId);

    /**
     * 获取待办任务
     *
     * @param page  页码
     * @param size  每页大小
     * @return 待办任务列表
     */
    Result<com.baomidou.mybatisplus.extension.plugins.pagination.Page<java.util.Map<String, Object>>> getPendingTasks(Integer page, Integer size);
}
```

- [ ] **Step 2: 创建账单审批 Service 实现**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.service.IBillApprovalService;
import com.mallmanagesystem.util.Result;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 账单审批服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BillApprovalServiceImpl implements IBillApprovalService {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private IWorkflowService workflowService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submitForApproval(List<Long> billIds) {
        try {
            // 验证账单状态
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
            for (ContractPaymentPlan bill : bills) {
                if (!"PENDING".equals(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 状态不是待审核，无法提交审批");
                }
            }

            // 提交到工作流
            for (Long billId : billIds) {
                workflowService.startProcess("BILL", billId, null);
            }

            return Result.success();
        } catch (Exception e) {
            log.error("提交账单审批失败", e);
            return Result.error("提交失败: " + e.getMessage());
        }
    }

    @Override
    public Result<List<Map<String, Object>>> getApprovalHistory(Long billId) {
        try {
            // 查询审批记录
            List<Map<String, Object>> history = workflowService.getApprovalHistory("BILL", billId);
            return Result.success(history);
        } catch (Exception e) {
            log.error("获取审批历史失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<Map<String, Object>>> getPendingTasks(Integer page, Integer size) {
        try {
            // 查询当前用户的待办任务
            Page<Map<String, Object>> result = workflowService.getPendingTasks("BILL", page, size);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取待办任务失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/
git commit -m "feat(invoice): 添加账单审批Service"
```

---

### Task 3.3: 创建商户确认 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IBillConfirmService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/BillConfirmServiceImpl.java`

- [ ] **Step 1: 创建商户确认 Service 接口**

```java
package com.mallmanagesystem.service;

import com.mallmanagesystem.util.Result;

/**
 * 账单确认服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IBillConfirmService {

    /**
     * 商户确认账单
     *
     * @param billIds 账单ID列表
     * @return 确认结果
     */
    Result<java.util.Map<String, Object>> confirmBills(java.util.List<Long> billIds);
}
```

- [ ] **Step 2: 创建商户确认 Service 实现**

```java
package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.ContractPaymentPlan;
import com.mallmanagesystem.mapper.ContractPaymentPlanMapper;
import com.mallmanagesystem.service.IBillConfirmService;
import com.mallmanagesystem.util.Result;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 账单确认服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BillConfirmServiceImpl implements IBillConfirmService {

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private com.mallmanagesystem.notification.NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Map<String, Object>> confirmBills(List<Long> billIds) {
        try {
            int confirmedCount = 0;

            for (Long billId : billIds) {
                ContractPaymentPlan bill = paymentPlanMapper.selectById(billId);
                if (bill == null) {
                    return Result.error("账单不存在: " + billId);
                }

                // 只允许确认状态为 CONFIRMED（商管已确认）的账单
                if (!"CONFIRMED".equals(bill.getStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 状态不允许确认");
                }

                // 更新状态为商户已确认
                ContractPaymentPlan update = new ContractPaymentPlan();
                update.setId(billId);
                update.setStatus("MERCHANT_CONFIRMED");
                update.setMerchantConfirmedTime(LocalDateTime.now());
                paymentPlanMapper.updateById(update);

                confirmedCount++;

                // 通知财务账单已确认
                notificationHelper.notify("BILL_MERCHANT_CONFIRMED", billId, bill.getBillNo());
            }

            Map<String, Object> result = new HashMap<>();
            result.put("confirmedCount", confirmedCount);
            return Result.success(result);
        } catch (Exception e) {
            log.error("确认账单失败", e);
            return Result.error("确认失败: " + e.getMessage());
        }
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/
git commit -m "feat(invoice): 添加商户确认Service"
```

---

**Chunk 3 完成！** 账单审批与确认服务已创建。准备进入 Chunk 4: 开票申请与记录服务。

---

## Chunk 4: 开票申请与记录服务

### Task 4.1: 创建开票申请 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IInvoiceRequestService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/InvoiceRequestServiceImpl.java`

- [ ] **Step 1: 创建开票申请 Service 接口**

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.BillInvoiceRequest;
import com.mallmanagesystem.util.Result;

import java.util.List;

/**
 * 开票申请服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IInvoiceRequestService {

    /**
     * 创建开票申请
     *
     * @param billIds     账单ID列表
     * @param deliverType 交付方式
     * @param remark      备注
     * @return 申请结果
     */
    Result<BillInvoiceRequest> createRequest(List<Long> billIds, String deliverType, String remark);

    /**
     * 获取我的申请列表
     *
     * @param status 状态筛选
     * @param page   页码
     * @param size   每页大小
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getMyRequests(String status, Integer page, Integer size);

    /**
     * 获取待开票申请列表（财务）
     *
     * @param page 页码
     * @param size 每页大小
     * @return 申请列表
     */
    Result<Page<BillInvoiceRequest>> getPendingRequests(Integer page, Integer size);

    /**
     * 获取申请详情
     *
     * @param requestId 申请ID
     * @return 申请详情
     */
    Result<BillInvoiceRequest> getRequestDetail(Long requestId);
}
```

- [ ] **Step 2: 创建开票申请 DTO 类**

```java
package com.mallmanagesystem.domain.dto;

import lombok.Data;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import java.util.List;

/**
 * 创建开票申请 DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Data
public class InvoiceRequestCreateDTO {

    /**
     * 账单ID列表
     */
    @NotEmpty(message = "请至少选择一张账单")
    @Max(value = 50, message = "单次申请最多关联50张账单")
    private List<Long> billIds;

    /**
     * 交付方式: 1=微信卡包 2=邮箱 1,2=两者
     */
    private String deliverType;

    /**
     * 备注
     */
    private String remark;
}
```

- [ ] **Step 3: 创建开票申请 Service 实现**

```java
package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.notification.NotificationHelper;
import com.mallmanagesystem.service.IInvoiceRequestService;
import com.mallmanagesystem.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 开票申请服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class InvoiceRequestServiceImpl implements IInvoiceRequestService {

    @Resource
    private BillInvoiceRequestMapper requestMapper;

    @Resource
    private BillInvoiceRequestItemMapper requestItemMapper;

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private MerchantMapper merchantMapper;

    @Resource
    private NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRequest> createRequest(List<Long> billIds, String deliverType, String remark) {
        try {
            // 1. 验证账单状态和权限
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);
            if (bills.size() != billIds.size()) {
                return Result.error("部分账单不存在");
            }

            Long merchantId = null;
            BigDecimal totalAmount = BigDecimal.ZERO;

            for (ContractPaymentPlan bill : bills) {
                // 验证状态：只有已付款或部分付款的账单可以开票
                if (!("PAID".equals(bill.getStatus()) || "PARTIAL".equals(bill.getStatus()))) {
                    return Result.error("账单 " + bill.getBillNo() + " 未付款，无法开票");
                }

                // 验证开票状态
                if ("APPLIED".equals(bill.getInvoiceStatus()) || "INVOICING".equals(bill.getInvoiceStatus())) {
                    return Result.error("账单 " + bill.getBillNo() + " 已申请开票");
                }

                // 验证金额：开票金额不能超过已付金额
                if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                    return Result.error("账单 " + bill.getBillNo() + " 已付金额为0");
                }

                if (merchantId == null) {
                    merchantId = bill.getContractId(); // 从合同获取商户
                }
                totalAmount = totalAmount.add(bill.getPaidAmount());
            }

            // 2. 获取商户开票信息
            Merchant merchant = merchantMapper.selectById(merchantId);
            if (merchant == null) {
                return Result.error("商户不存在");
            }

            // 3. 创建申请记录
            BillInvoiceRequest request = new BillInvoiceRequest();
            request.setRequestNo(generateRequestNo());
            request.setMerchantId(merchantId);
            request.setMerchantName(merchant.getMerchantName());
            request.setTitleType(merchant.getInvoiceTitleType());
            request.setBuyerName(merchant.getInvoiceTitleName());
            request.setBuyerTaxNo(merchant.getInvoiceTaxNo());
            request.setBuyerPhone(merchant.getInvoicePhone());
            request.setBuyerEmail(merchant.getInvoiceEmail());
            request.setBuyerOpenId(merchant.getInvoiceOpenId());
            request.setDeliverType(deliverType);
            request.setTotalAmount(totalAmount);
            request.setStatus("PENDING");
            request.setRemark(remark);
            requestMapper.insert(request);

            // 4. 创建申请明细
            for (ContractPaymentPlan bill : bills) {
                BillInvoiceRequestItem item = new BillInvoiceRequestItem();
                item.setRequestId(request.getId());
                item.setBillId(bill.getId());
                item.setBillNo(bill.getBillNo());
                item.setAmount(bill.getPaidAmount());
                requestItemMapper.insert(item);

                // 更新账单开票状态
                ContractPaymentPlan update = new ContractPaymentPlan();
                update.setId(bill.getId());
                update.setInvoiceStatus("APPLIED");
                paymentPlanMapper.updateById(update);
            }

            // 5. 发送通知
            notificationHelper.notify("INVOICE_REQUEST_SUBMITTED", request.getId(), request.getRequestNo());

            return Result.success(request);
        } catch (Exception e) {
            log.error("创建开票申请失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRequest>> getMyRequests(String status, Integer page, Integer size) {
        try {
            Page<BillInvoiceRequest> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRequest> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRequest::getDeleted, 0);
            if (!"ALL".equals(status) && StrUtil.isNotBlank(status)) {
                wrapper.eq(BillInvoiceRequest::getStatus, status);
            }
            wrapper.orderByDesc(BillInvoiceRequest::getCreateTime);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取申请列表失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRequest>> getPendingRequests(Integer page, Integer size) {
        try {
            Page<BillInvoiceRequest> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRequest> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRequest::getDeleted, 0);
            wrapper.in(BillInvoiceRequest::getStatus, List.of("PENDING", "PROCESSING"));
            wrapper.orderByAsc(BillInvoiceRequest::getCreateTime);
            Page<BillInvoiceRequest> result = requestMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取待开票申请失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Override
    public Result<BillInvoiceRequest> getRequestDetail(Long requestId) {
        try {
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }
            return Result.success(request);
        } catch (Exception e) {
            log.error("获取申请详情失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    /**
     * 生成申请编号
     */
    private String generateRequestNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Long count = requestMapper.selectCount(
                new LambdaQueryWrapper<BillInvoiceRequest>()
                        .likeRight(BillInvoiceRequest::getRequestNo, "INV" + dateStr)
        );
        return String.format("INV%s%04d", dateStr, count + 1);
    }
}
```

- [ ] **Step 4: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 5: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/ backend/src/main/java/com/mallmanagesystem/domain/dto/
git commit -m "feat(invoice): 添加开票申请Service"
```

---

### Task 4.2: 创建发票记录 Service

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/service/IInvoiceRecordService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/service/impl/InvoiceRecordServiceImpl.java`

- [ ] **Step 1: 创建发票记录 Service 接口**

```java
package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import com.mallmanagesystem.util.Result;

import java.util.List;

/**
 * 发票记录服务
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface IInvoiceRecordService {

    /**
     * 执行开票
     *
     * @param requestId    申请ID
     * @param invoiceType  发票类型
     * @param remark       备注
     * @return 开票结果
     */
    Result<BillInvoiceRecord> issueInvoice(Long requestId, String invoiceType, String remark);

    /**
     * 查询开票状态
     *
     * @param recordId 发票记录ID
     * @return 开票状态
     */
    Result<BillInvoiceRecord> queryInvoiceStatus(Long recordId);

    /**
     * 发票红冲
     *
     * @param recordId 发票记录ID
     * @param reason   红冲原因
     * @return 红冲结果
     */
    Result<Void> redFlushInvoice(Long recordId, String reason);

    /**
     * 补交付
     *
     * @param recordId     发票记录ID
     * @param deliverType  交付方式
     * @param buyerEmail   邮箱（可选）
     * @return 补交付结果
     */
    Result<Void> deliverInvoice(Long recordId, String deliverType, String buyerEmail);

    /**
     * 获取发票记录列表
     *
     * @param page 页码
     * @param size 每页大小
     * @return 发票记录列表
     */
    Result<Page<BillInvoiceRecord>> getInvoiceRecords(Integer page, Integer size);
}
```

- [ ] **Step 2: 创建发票记录 Service 实现**

```java
package com.mallmanagesystem.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.invoice.InvoicePlatformRouter;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.service.IInvoiceRecordService;
import com.mallmanagesystem.util.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 发票记录服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class InvoiceRecordServiceImpl implements IInvoiceRecordService {

    @Resource
    private BillInvoiceRequestMapper requestMapper;

    @Resource
    private BillInvoiceRecordMapper recordMapper;

    @Resource
    private BillInvoiceRequestItemMapper requestItemMapper;

    @Resource
    private ContractPaymentPlanMapper paymentPlanMapper;

    @Resource
    private InvoicePlatformRouter platformRouter;

    @Resource
    private com.mallmanagesystem.notification.NotificationHelper notificationHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<BillInvoiceRecord> issueInvoice(Long requestId, String invoiceType, String remark) {
        try {
            // 1. 获取申请信息
            BillInvoiceRequest request = requestMapper.selectById(requestId);
            if (request == null) {
                return Result.error("申请不存在");
            }
            if (!"PENDING".equals(request.getStatus())) {
                return Result.error("申请状态不允许开票");
            }

            // 2. 获取关联账单
            List<BillInvoiceRequestItem> items = requestItemMapper.selectList(
                    new LambdaQueryWrapper<BillInvoiceRequestItem>()
                            .eq(BillInvoiceRequestItem::getRequestId, requestId)
            );
            List<Long> billIds = items.stream().map(BillInvoiceRequestItem::getBillId).collect(Collectors.toList());
            List<ContractPaymentPlan> bills = paymentPlanMapper.selectBatchIds(billIds);

            // 3. 构造商品明细
            List<InvoiceIssueCommand.InvoiceItem> commandItems = new ArrayList<>();
            for (ContractPaymentPlan bill : bills) {
                InvoiceIssueCommand.InvoiceItem item = new InvoiceIssueCommand.InvoiceItem();
                item.setGoodsName("不动产租赁服务"); // 默认商品名称
                item.setTaxClassifyCode("3040502020000000000"); // 默认税收分类编码
                item.setUnit("月");
                item.setQuantity(BigDecimal.ONE);
                item.setUnitPrice(bill.getPaidAmount());
                item.setAmount(bill.getPaidAmount());
                item.setTaxRate(new BigDecimal("0.09")); // 默认9%税率
                item.setTaxAmount(bill.getPaidAmount().multiply(new BigDecimal("0.09"))
                        .divide(new BigDecimal("1.09"), 2, BigDecimal.ROUND_HALF_UP));
                commandItems.add(item);
            }

            // 4. 构造开票指令
            InvoiceIssueCommand command = new InvoiceIssueCommand();
            command.setBillNo(request.getRequestNo());
            command.setInvoiceType(invoiceType);
            command.setTitleType(String.valueOf(request.getTitleType()));
            command.setBuyerName(request.getBuyerName());
            command.setBuyerTaxNo(request.getBuyerTaxNo());
            command.setBuyerPhone(request.getBuyerPhone());
            command.setBuyerEmail(request.getBuyerEmail());
            command.setDeliverType(request.getDeliverType());
            command.setBuyerOpenId(request.getBuyerOpenId());
            command.setTotalAmount(request.getTotalAmount());
            command.setRemark(remark);
            command.setItems(commandItems);

            // 5. 更新申请状态
            BillInvoiceRequest updateRequest = new BillInvoiceRequest();
            updateRequest.setId(requestId);
            updateRequest.setStatus("PROCESSING");
            requestMapper.updateById(updateRequest);

            // 更新账单开票状态
            for (ContractPaymentPlan bill : bills) {
                ContractPaymentPlan updateBill = new ContractPaymentPlan();
                updateBill.setId(bill.getId());
                updateBill.setInvoiceStatus("INVOICING");
                paymentPlanMapper.updateById(updateBill);
            }

            // 6. 调用开票平台
            InvoiceResult invoiceResult = platformRouter.getActivePlatform().issue(command);

            // 7. 保存发票记录
            BillInvoiceRecord record = new BillInvoiceRecord();
            record.setRecordNo(generateRecordNo());
            record.setRequestId(requestId);
            record.setPlatform(platformRouter.getActivePlatform().getPlatformCode());
            record.setPlatformBillNo(command.getBillNo());
            record.setPlatformRequestId(invoiceResult.getPlatformRequestId());
            record.setInvoiceType(invoiceType);
            record.setInvoiceNo(invoiceResult.getInvoiceNo());
            record.setInvoiceDate(LocalDateTime.parse(invoiceResult.getInvoiceDate(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            record.setInvoiceAmount(invoiceResult.getInvoiceAmount());
            record.setPdfUrl(invoiceResult.getPdfUrl());
            record.setQrCode(invoiceResult.getQrCode());
            record.setStatus("ACTIVE");
            recordMapper.insert(record);

            // 8. 更新申请和账单状态
            updateRequest.setStatus("DONE");
            requestMapper.updateById(updateRequest);

            for (ContractPaymentPlan bill : bills) {
                ContractPaymentPlan updateBill = new ContractPaymentPlan();
                updateBill.setId(bill.getId());
                updateBill.setInvoiceStatus("INVOICED");
                paymentPlanMapper.updateById(updateBill);
            }

            // 9. 发送通知
            notificationHelper.notify("INVOICE_ISSUED", record.getId(), record.getInvoiceNo());

            return Result.success(record);
        } catch (Exception e) {
            log.error("开票失败", e);
            // 更新状态为失败
            BillInvoiceRequest updateRequest = new BillInvoiceRequest();
            updateRequest.setId(requestId);
            updateRequest.setStatus("FAILED");
            requestMapper.updateById(updateRequest);
            return Result.error("开票失败: " + e.getMessage());
        }
    }

    @Override
    public Result<BillInvoiceRecord> queryInvoiceStatus(Long recordId) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 调用平台查询接口
            InvoiceResult result = platformRouter.getActivePlatform()
                    .query(record.getPlatformBillNo(), record.getInvoiceNo(), "1");

            if (result.isSuccess()) {
                return Result.success(record);
            } else {
                return Result.error("查询失败: " + result.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("查询发票状态失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> redFlushInvoice(Long recordId, String reason) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }
            if (!"ACTIVE".equals(record.getStatus())) {
                return Result.error("发票状态不允许红冲");
            }

            // 构造红冲指令
            RedFlushCommand command = new RedFlushCommand();
            command.setOriginalInvoiceNo(record.getInvoiceNo());
            command.setReason(reason);
            command.setBillNo("RED-" + record.getRecordNo());

            // 调用红冲接口
            InvoiceResult result = platformRouter.getActivePlatform().redFlush(command);

            if (result.isSuccess()) {
                // 更新发票状态
                BillInvoiceRecord update = new BillInvoiceRecord();
                update.setId(recordId);
                update.setStatus("RED_FLUSHED");
                update.setRedFlushReason(reason);
                update.setRedFlushTime(LocalDateTime.now());
                update.setRedFlushBy(com.mallmanagesystem.utils.SecurityUtils.getUsername());
                recordMapper.updateById(update);

                return Result.success();
            } else {
                return Result.error("红冲失败: " + result.getErrorMessage());
            }
        } catch (Exception e) {
            log.error("红冲失败", e);
            return Result.error("红冲失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Void> deliverInvoice(Long recordId, String deliverType, String buyerEmail) {
        try {
            BillInvoiceRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                return Result.error("发票记录不存在");
            }

            // 构造补交付指令
            DeliverCommand command = new DeliverCommand();
            command.setInvoiceNo(record.getInvoiceNo());
            command.setDeliverType(deliverType);
            if ("2".equals(deliverType)) {
                command.setBuyerEmail(buyerEmail);
            }

            // 调用补交付接口
            platformRouter.getActivePlatform().deliver(command);

            return Result.success();
        } catch (Exception e) {
            log.error("补交付失败", e);
            return Result.error("补交付失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Page<BillInvoiceRecord>> getInvoiceRecords(Integer page, Integer size) {
        try {
            Page<BillInvoiceRecord> pageInfo = new Page<>(page, size);
            LambdaQueryWrapper<BillInvoiceRecord> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(BillInvoiceRecord::getDeleted, 0);
            wrapper.orderByDesc(BillInvoiceRecord::getCreateTime);
            Page<BillInvoiceRecord> result = recordMapper.selectPage(pageInfo, wrapper);
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取发票记录失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    /**
     * 生成发票记录编号
     */
    private String generateRecordNo() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        Long count = recordMapper.selectCount(
                new LambdaQueryWrapper<BillInvoiceRecord>()
                        .likeRight(BillInvoiceRecord::getRecordNo, "INVREC" + dateStr)
        );
        return String.format("INVREC%s%04d", dateStr, count + 1);
    }
}
```

- [ ] **Step 3: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 4: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/
git commit -m "feat(invoice): 添加发票记录Service"
```

---

**Chunk 4 完成！** 开票申请与记录服务已创建。准备进入 Chunk 5: Controller 层实现。

---

## Chunk 5: Controller 层实现

### Task 5.1: 创建账单审批 Controller

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/BillApprovalController.java`

- [ ] **Step 1: 创建账单审批 Controller**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.service.IBillApprovalService;
import com.mallmanagesystem.util.Result;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 账单审批控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/bill/approval")
public class BillApprovalController {

    @Resource
    private IBillApprovalService billApprovalService;

    /**
     * 提交账单审批
     */
    @PostMapping("/submit")
    @PreAuthorize("hasAuthority('bill:approval:submit')")
    @Log(module = "账单审批", function = "提交审批", description = "提交账单审批",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> submitForApproval(@RequestBody Map<String, List<Long>> params) {
        List<Long> billIds = params.get("billIds");
        return billApprovalService.submitForApproval(billIds);
    }

    /**
     * 获取审批历史
     */
    @GetMapping("/history/{billId}")
    @PreAuthorize("hasAuthority('bill:approval:query')")
    public Result<List<Map<String, Object>>> getApprovalHistory(@PathVariable Long billId) {
        return billApprovalService.getApprovalHistory(billId);
    }

    /**
     * 获取待办任务
     */
    @GetMapping("/pending-tasks")
    @PreAuthorize("hasAuthority('bill:approval:query')")
    public Result<Page<Map<String, Object>>> getPendingTasks(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return billApprovalService.getPendingTasks(page, size);
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/BillApprovalController.java
git commit -m "feat(invoice): 添加账单审批Controller"
```

---

### Task 5.2: 创建商户确认 Controller

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/BillConfirmController.java`

- [ ] **Step 1: 创建商户确认 Controller**

```java
package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.service.IBillConfirmService;
import com.mallmanagesystem.util.Result;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 账单确认控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/bill/confirm")
public class BillConfirmController {

    @Resource
    private IBillConfirmService billConfirmService;

    /**
     * 商户确认账单
     */
    @PostMapping
    @Log(module = "账单管理", function = "商户确认账单", description = "商户确认账单",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Map<String, Object>> confirmBills(@RequestBody Map<String, List<Long>> params) {
        List<Long> billIds = params.get("billIds");
        return billConfirmService.confirmBills(billIds);
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/BillConfirmController.java
git commit -m "feat(invoice): 添加商户确认Controller"
```

---

### Task 5.3: 创建开票 Controller

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/controller/InvoiceController.java`

- [ ] **Step 1: 创建开票 Controller**

```java
package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.entity.BillInvoiceRecord;
import com.mallmanagesystem.service.IInvoiceRequestService;
import com.mallmanagesystem.service.IInvoiceRecordService;
import com.mallmanagesystem.util.Result;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 开票控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@RestController
@RequestMapping("/invoice")
public class InvoiceController {

    @Resource
    private IInvoiceRequestService invoiceRequestService;

    @Resource
    private IInvoiceRecordService invoiceRecordService;

    // ========== 开票申请接口 ==========

    /**
     * 创建开票申请（商户端）
     */
    @PostMapping("/request/create")
    @Log(module = "开票申请", function = "创建开票申请", description = "商户创建开票申请",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<?> createRequest(@RequestBody Map<String, Object> params) {
        List<Long> billIds = (List<Long>) params.get("billIds");
        String deliverType = (String) params.get("deliverType");
        String remark = (String) params.get("remark");
        return invoiceRequestService.createRequest(billIds, deliverType, remark);
    }

    /**
     * 我的申请列表（商户端）
     */
    @GetMapping("/request/my")
    public Result<Page<?>> getMyRequests(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceRequestService.getMyRequests(status, page, size);
    }

    /**
     * 待开票申请列表（财务）
     */
    @GetMapping("/request/pending")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Page<?>> getPendingRequests(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceRequestService.getPendingRequests(page, size);
    }

    /**
     * 申请详情
     */
    @GetMapping("/request/{id}")
    public Result<?> getRequestDetail(@PathVariable Long id) {
        return invoiceRequestService.getRequestDetail(id);
    }

    // ========== 财务开票接口 ==========

    /**
     * 执行开票
     */
    @PostMapping("/issue")
    @PreAuthorize("hasAuthority('invoice:issue')")
    @Log(module = "发票管理", function = "开具发票", description = "财务开具数电票",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<BillInvoiceRecord> issueInvoice(@RequestBody Map<String, Object> params) {
        Long requestId = Long.valueOf(params.get("requestId").toString());
        String invoiceType = (String) params.get("invoiceType");
        String remark = (String) params.get("remark");
        return invoiceRecordService.issueInvoice(requestId, invoiceType, remark);
    }

    /**
     * 查询开票状态
     */
    @GetMapping("/record/{id}/status")
    public Result<?> queryInvoiceStatus(@PathVariable Long id) {
        return invoiceRecordService.queryInvoiceStatus(id);
    }

    /**
     * 发票红冲
     */
    @PostMapping("/red-flush")
    @PreAuthorize("hasAuthority('invoice:redflush')")
    @Log(module = "发票管理", function = "发票红冲", description = "红冲发票",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> redFlushInvoice(@RequestBody Map<String, Object> params) {
        Long recordId = Long.valueOf(params.get("recordId").toString());
        String reason = (String) params.get("reason");
        return invoiceRecordService.redFlushInvoice(recordId, reason);
    }

    /**
     * 补交付
     */
    @PostMapping("/deliver")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Void> deliverInvoice(@RequestBody Map<String, Object> params) {
        Long recordId = Long.valueOf(params.get("recordId").toString());
        String deliverType = (String) params.get("deliverType");
        String buyerEmail = (String) params.get("buyerEmail");
        return invoiceRecordService.deliverInvoice(recordId, deliverType, buyerEmail);
    }

    /**
     * 发票记录列表
     */
    @GetMapping("/record/list")
    @PreAuthorize("hasAuthority('invoice:manage')")
    public Result<Page<?>> getInvoiceRecords(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        return invoiceRecordService.getInvoiceRecords(page, size);
    }
}
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/InvoiceController.java
git commit -m "feat(invoice): 添加开票Controller"
```

---

**Chunk 5 完成！** Controller 层已实现。准备进入 Chunk 6: 通知集成。

---

## Chunk 6: 通知集成

### Task 6.1: 注册通知模板

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/notification/NotificationTemplateRegistry.java`

- [ ] **Step 1: 在 NotificationTemplateRegistry 的 init() 方法中添加开票相关模板**

```java
// 在 NotificationTemplateRegistry.java 的 init() 方法末尾添加

// ===== 开票相关 =====
register(NotificationTemplate.builder()
        .key("BILL_SUBMITTED")
        .type("APPROVAL")
        .titlePattern("账单待审批 - {bizNo}")
        .contentPattern("账单 {bizNo} 已提交审批，请及时处理")
        .linkPattern("/payment/bill?id={bizId}")
        .recipientRoles(Arrays.asList("operation_manager"))
        .notifyCreator(false)
        .priority("NORMAL")
        .bizType("BILL")
        .build());

register(NotificationTemplate.builder()
        .key("BILL_APPROVED")
        .type("BUSINESS")
        .titlePattern("账单审批通过 - {bizNo}")
        .contentPattern("账单 {bizNo} 已通过审批")
        .linkPattern("/payment/bill?id={bizId}")
        .recipientRoles(Arrays.asList("finance_manager"))
        .notifyCreator(true)
        .priority("NORMAL")
        .bizType("BILL")
        .build());

register(NotificationTemplate.builder()
        .key("BILL_REJECTED")
        .type("APPROVAL")
        .titlePattern("账单审批驳回 - {bizNo}")
        .contentPattern("账单 {bizNo} 审批被驳回")
        .linkPattern("/payment/bill?id={bizId}")
        .recipientRoles(Collections.emptyList())
        .notifyCreator(true)
        .priority("NORMAL")
        .bizType("BILL")
        .build());

register(NotificationTemplate.builder()
        .key("BILL_READY_FOR_CONFIRM")
        .type("BUSINESS")
        .titlePattern("账单待确认 - {bizNo}")
        .contentPattern("您有新的账单需要确认，金额：{amount}元，请及时处理")
        .linkPattern("/pages/bill/detail?id={bizId}")
        .notifyCreator(true)
        .priority("NORMAL")
        .bizType("BILL")
        .build());

register(NotificationTemplate.builder()
        .key("BILL_MERCHANT_CONFIRMED")
        .type("BUSINESS")
        .titlePattern("账单已确认 - {bizNo}")
        .contentPattern("商户已确认账单 {bizNo}")
        .linkPattern("/payment/bill?id={bizId}")
        .recipientRoles(Arrays.asList("finance_manager"))
        .notifyCreator(false)
        .priority("NORMAL")
        .bizType("BILL")
        .build());

register(NotificationTemplate.builder()
        .key("INVOICE_REQUEST_SUBMITTED")
        .type("BUSINESS")
        .titlePattern("开票申请 - {bizNo}")
        .contentPattern("商户提交了开票申请 {bizNo}")
        .linkPattern("/payment/invoice/request?id={bizId}")
        .recipientRoles(Arrays.asList("finance_manager"))
        .notifyCreator(false)
        .priority("NORMAL")
        .bizType("INVOICE")
        .build());

register(NotificationTemplate.builder()
        .key("INVOICE_ISSUED")
        .type("BUSINESS")
        .titlePattern("发票已开具 - {bizNo}")
        .contentPattern("您的发票已开具，发票号：{bizNo}")
        .linkPattern("/pages/invoice/detail?id={bizId}")
        .notifyCreator(true)
        .priority("NORMAL")
        .bizType("INVOICE")
        .build());

register(NotificationTemplate.builder()
        .key("INVOICE_FAILED")
        .type("SYSTEM")
        .titlePattern("开票失败 - {bizNo}")
        .contentPattern("开票申请 {bizNo} 失败，请检查")
        .linkPattern("/payment/invoice/request?id={bizId}")
        .recipientRoles(Arrays.asList("finance_manager"))
        .notifyCreator(false)
        .priority("HIGH")
        .bizType("INVOICE")
        .build());
```

- [ ] **Step 2: 验证编译**

```bash
cd D:/Rebuild4PR/backend
export JAVA_HOME="/d/java/jdk1.8.0_251"
export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
mvn compile -q
```

Expected: 编译通过，无错误

- [ ] **Step 3: 提交**

```bash
git add backend/src/main/java/com/mallmanagesystem/notification/NotificationTemplateRegistry.java
git commit -m "feat(invoice): 注册开票相关通知模板"
```

---

**Chunk 6 完成！** 通知集成已添加。后端核心功能已完成！

---

## 后续阶段

以下阶段将在确认前序阶段完成后继续：

- **Chunk 7-8:** 前端商管后台页面（账单管理、开票对话框等）
- **Chunk 9-10:** 商户小程序页面（账单列表、确认、申请开票等）
- **Chunk 11:** 单元测试与集成测试
- **Chunk 12:** 配置文件与文档更新

---

**计划完成！** 已保存到 `docs/superpowers/plans/2026-03-12-invoice-system-implementation.md`。
