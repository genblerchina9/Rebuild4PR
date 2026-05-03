package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 保证金台账实体
 */
@Data
@TableName("merchant_deposit")
public class MerchantDeposit implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    private Long orgId;

    /** 保证金编号 */
    private String depositNo;

    /** 商户ID */
    private Long merchantId;

    /** 商户名称（冗余） */
    private String merchantName;

    /** 关联合同ID */
    private Long contractId;

    /** 合同编号（冗余） */
    private String contractNo;

    /** 类型：RENT_DEPOSIT/PROPERTY_DEPOSIT/RENOVATION_DEPOSIT/UTILITY_DEPOSIT/INTENTION_DEPOSIT（兼容旧数据，新数据使用 feeItemId） */
    private String depositType;

    /** 关联费用项目ID（动态保证金类型） */
    private Long feeItemId;

    /** 费用项目名称（冗余展示） */
    private String feeItemName;

    /** 来源：CONTRACT/RENOVATION/UTILITY/INTENTION/MANUAL */
    private String sourceType;

    /** 来源单据ID */
    private Long sourceId;

    /** 来源单号 */
    private String sourceNo;

    /** 保证金总额 */
    private BigDecimal totalAmount;

    /** 已扣除金额 */
    private BigDecimal deductedAmount;

    /** 已退还金额 */
    private BigDecimal refundedAmount;

    /** 可用余额 */
    private BigDecimal balance;

    /** 状态：PENDING待收/COLLECTED已收/DEDUCTING扣款中/REFUNDING退款中/REFUNDED已退/CLOSED已结清 */
    private String status;

    /** 收缴日期 */
    private LocalDate receiveDate;

    /** 收款方式 */
    private String receiveMethod;

    /** 收款凭证 */
    private String receiveVoucher;

    /** 收款人 */
    private String receiveBy;

    /** 收据号 */
    private String receiptNo;

    /** 是否意向金 */
    private Integer isIntention;

    /** 意向ID */
    private Long intentionId;

    /** 是否已转正式合同 */
    private Integer convertedToContract;

    /** 转换后的保证金ID */
    private Long convertedDepositId;

    /** 备注 */
    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    // ========== 类型常量 ==========
    public static final String TYPE_RENT_DEPOSIT = "RENT_DEPOSIT";
    public static final String TYPE_PROPERTY_DEPOSIT = "PROPERTY_DEPOSIT";
    public static final String TYPE_RENOVATION_DEPOSIT = "RENOVATION_DEPOSIT";
    public static final String TYPE_UTILITY_DEPOSIT = "UTILITY_DEPOSIT";
    public static final String TYPE_INTENTION_DEPOSIT = "INTENTION_DEPOSIT";

    // ========== 来源常量 ==========
    public static final String SOURCE_CONTRACT = "CONTRACT";
    public static final String SOURCE_RENOVATION = "RENOVATION";
    public static final String SOURCE_UTILITY = "UTILITY";
    public static final String SOURCE_INTENTION = "INTENTION";
    public static final String SOURCE_MANUAL = "MANUAL";

    // ========== 状态常量 ==========
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_COLLECTED = "COLLECTED";
    public static final String STATUS_DEDUCTING = "DEDUCTING";
    public static final String STATUS_REFUNDING = "REFUNDING";
    public static final String STATUS_REFUNDED = "REFUNDED";
    public static final String STATUS_CLOSED = "CLOSED";
}
