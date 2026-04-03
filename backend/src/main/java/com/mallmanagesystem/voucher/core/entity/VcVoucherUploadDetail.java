package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 分组凭证上传明细表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_voucher_upload_detail")
public class VcVoucherUploadDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 关联vc_voucher_record.id */
    @TableField("record_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long recordId;

    /** 分组值（如客商代码03G001） */
    @TableField("group_value")
    private String groupValue;

    /** 该组包含的分录行数 */
    @TableField("item_count")
    private Integer itemCount;

    /** 该组借方合计 */
    @TableField("debit_amount")
    private BigDecimal debitAmount;

    /** 该组贷方合计 */
    @TableField("credit_amount")
    private BigDecimal creditAmount;

    /** 状态(PENDING/SUCCESS/FAILED) */
    @TableField("status")
    private String status;

    /** NC返回的错误信息 */
    @TableField("error_message")
    private String errorMessage;

    /** ERP返回的凭证号 */
    @TableField("erp_voucher_no")
    private String erpVoucherNo;

    /** 分组XML文件路径 */
    @TableField("file_path")
    private String filePath;

    /** 分组XML内容（GZIP+Base64压缩） */
    @TableField("file_content")
    private String fileContent;

    /** 删除标记(0:未删除,1:已删除) */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
