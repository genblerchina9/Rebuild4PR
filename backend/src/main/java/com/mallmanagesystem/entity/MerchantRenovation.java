package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 装修管理实体类
 *
 * @author system
 * @since 2026-02-15
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_renovation")
public class MerchantRenovation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 关联合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 铺位ID */
    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /** 品牌ID */
    @TableField("brand_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long brandId;

    /** 商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 申请日期 */
    @TableField("apply_date")
    private LocalDate applyDate;

    /** 计划开工日期 */
    @TableField("planned_start_date")
    private LocalDate plannedStartDate;

    /** 计划竣工日期 */
    @TableField("planned_end_date")
    private LocalDate plannedEndDate;

    /** 装修方案描述 */
    @TableField("renovation_description")
    private String renovationDescription;

    /** 许可日期 */
    @TableField("permit_date")
    private LocalDate permitDate;

    /** 许可人 */
    @TableField("permit_by")
    private String permitBy;

    /** 实际开工日期 */
    @TableField("actual_start_date")
    private LocalDate actualStartDate;

    /** 实际竣工日期 */
    @TableField("actual_end_date")
    private LocalDate actualEndDate;

    /** 验收日期 */
    @TableField("acceptance_date")
    private LocalDate acceptanceDate;

    /** 验收人 */
    @TableField("acceptance_by")
    private String acceptanceBy;

    /** 验收结果：PASSED/FAILED */
    @TableField("acceptance_result")
    private String acceptanceResult;

    /** 验收备注 */
    @TableField("acceptance_remark")
    private String acceptanceRemark;

    /** 装修状态：APPLIED/PERMITTED/IN_PROGRESS/COMPLETED/ACCEPTED/REJECTED */
    @TableField("status")
    private String status;

    /** 附件JSON */
    @TableField("attachments")
    private String attachments;

    /** 启用状态：0停用 1正常 */
    @TableField("status_flag")
    private Integer statusFlag;

    /** 删除标志：0未删除 1已删除 */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建者 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新者 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 备注 */
    @TableField("remark")
    private String remark;

    // ========== 非数据库字段 ==========

    /** 商户名称 */
    @TableField(exist = false)
    private String merchantName;

    /** 品牌名称 */
    @TableField(exist = false)
    private String brandName;

    /** 铺位名称 */
    @TableField(exist = false)
    private String shopName;

    /** 合同编号 */
    @TableField(exist = false)
    private String contractNo;
}
