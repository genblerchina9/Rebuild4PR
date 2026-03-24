package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 保证金凭证附件实体
 */
@Data
@TableName("merchant_deposit_voucher")
public class MerchantDepositVoucher implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 操作记录ID */
    private Long recordId;

    /** 凭证类型 */
    private String voucherType;

    /** 文件名 */
    private String fileName;

    /** 文件URL */
    private String fileUrl;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 说明 */
    private String remark;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    // ========== 凭证类型常量 ==========
    public static final String TYPE_CONTRACT_CLAUSE = "CONTRACT_CLAUSE";
    public static final String TYPE_ARREARS_RECORD = "ARREARS_RECORD";
    public static final String TYPE_BREACH_PHOTO = "BREACH_PHOTO";
    public static final String TYPE_DAMAGE_PHOTO = "DAMAGE_PHOTO";
    public static final String TYPE_PAYMENT_VOUCHER = "PAYMENT_VOUCHER";
    public static final String TYPE_REFUND_VOUCHER = "REFUND_VOUCHER";
    public static final String TYPE_RECEIVE_VOUCHER = "RECEIVE_VOUCHER";
    public static final String TYPE_OTHER = "OTHER";
}
