package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 凭证结转记录表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_voucher_record")
public class VcVoucherRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证定义ID（关联vc_voucher_def） */
    @TableField("voucher_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long voucherId;

    /** ERP类型(NC/KINGDEE/SAP) */
    @TableField("erp_type")
    private String erpType;

    /** 凭证日期 */
    @TableField("voucher_date")
    private LocalDateTime voucherDate;

    /** 录入日期 */
    @TableField("input_date")
    private LocalDateTime inputDate;

    /** 录入人员ID */
    @TableField("input_user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long inputUserId;

    /** 录入人员姓名 */
    @TableField("input_user_name")
    private String inputUserName;

    /** 结转状态(SUCCESS/FAILED/PROCESSING/PREVIEW/PARTIAL) */
    @TableField("status")
    private String status;

    /** 错误信息（失败时记录） */
    @TableField("error_message")
    private String errorMessage;

    /** 部门代码 */
    @TableField("ou_code")
    private String ouCode;

    /** 部门名称 */
    @TableField("ou_name")
    private String ouName;

    /** XML文件路径 */
    @TableField("file_path")
    private String filePath;

    /** XML文件内容（GZIP+Base64压缩） */
    @TableField("file_content")
    private String fileContent;

    /** 凭证号 */
    @TableField("voucher_no")
    private String voucherNo;

    /** 凭证摘要 */
    @TableField("voucher_summary")
    private String voucherSummary;

    /** 上传标识(1=上传,空=预演) */
    @TableField("upload_flag")
    private String uploadFlag;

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

    /** 备注 */
    @TableField("remark")
    private String remark;
}
