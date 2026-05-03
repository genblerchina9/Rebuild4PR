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

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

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

    /** 装修类型：STANDARD/SIMPLE/MAJOR */
    @TableField("renovation_type")
    private String renovationType;

    /** 装修预算（万元） */
    @TableField("renovation_budget")
    private java.math.BigDecimal renovationBudget;

    /** 商户联系人 */
    @TableField("merchant_contact")
    private String merchantContact;

    /** 商户联系电话 */
    @TableField("merchant_contact_phone")
    private String merchantContactPhone;

    /** 装修负责人 */
    @TableField("renovation_manager")
    private String renovationManager;

    /** 装修负责人电话 */
    @TableField("renovation_manager_phone")
    private String renovationManagerPhone;

    /** 装修公司名称 */
    @TableField("renovation_company")
    private String renovationCompany;

    /** 施工许可证号 */
    @TableField("construction_permit")
    private String constructionPermit;

    /** 进场须知已确认：0否 1是 */
    @TableField("entry_notice_confirmed")
    private Integer entryNoticeConfirmed;

    /** 进场备注 */
    @TableField("entry_remark")
    private String entryRemark;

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

    /** 验收检查项JSON */
    @TableField("acceptance_checklist")
    private String acceptanceChecklist;

    /** 整改期限（验收驳回时） */
    @TableField("rectification_deadline")
    private LocalDate rectificationDeadline;

    /** 证照核验JSON */
    @TableField("license_checklist")
    private String licenseChecklist;

    /** 开业备注 */
    @TableField("opening_remark")
    private String openingRemark;

    /** 实际开业日期 */
    @TableField("opening_date")
    private LocalDate openingDate;

    /** 开业确认人 */
    @TableField("opening_by")
    private String openingBy;

    /** 验收驳回原因 */
    @TableField("reject_reason")
    private String rejectReason;

    /** 状态：PENDING_ENTRY/RENOVATING/PENDING_OPENING/OPENED */
    @TableField("status")
    private String status;

    /** 附件JSON */
    @TableField("attachments")
    private String attachments;

    /** 图纸附件JSON [{name,url,size}] */
    @TableField("blueprint_attachments")
    private String blueprintAttachments;

    /** 图纸提交日期 */
    @TableField("blueprint_submit_date")
    private LocalDate blueprintSubmitDate;

    /** 图纸提交人 */
    @TableField("blueprint_submit_by")
    private String blueprintSubmitBy;

    /** 图纸提交次数 */
    @TableField("blueprint_submission_count")
    private Integer blueprintSubmissionCount;

    /** 审图日期 */
    @TableField("blueprint_review_date")
    private LocalDate blueprintReviewDate;

    /** 审图审核人 */
    @TableField("blueprint_review_by")
    private String blueprintReviewBy;

    /** 审图结果：APPROVED/REJECTED */
    @TableField("blueprint_review_result")
    private String blueprintReviewResult;

    /** 审图驳回原因 */
    @TableField("blueprint_reject_reason")
    private String blueprintRejectReason;

    /** 审图审核备注 */
    @TableField("blueprint_review_remark")
    private String blueprintReviewRemark;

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
