package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商户洽谈记录实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("merchant_negotiation")
public class MerchantNegotiation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 洽谈ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 品牌ID
     */
    @TableField("brand_id")
    private String brandId;

    /**
     * 品牌名称
     */
    @TableField("brand_name")
    private String brandName;

    /**
     * 关联铺位ID
     */
    @TableField("asset_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assetId;

    /**
     * 关联任务ID
     */
    @TableField("task_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long taskId;

    /**
     * 关联意向ID
     */
    @TableField("intention_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long intentionId;

    /**
     * 洽谈日期
     */
    @TableField("negotiation_date")
    private LocalDateTime negotiationDate;

    /**
     * 洽谈方式（VISIT拜访 PHONE电话 ONLINE线上）
     */
    @TableField("negotiation_type")
    private String negotiationType;

    /**
     * 洽谈轮次（FIRST初次 SECOND二次 FINAL最终）
     */
    @TableField("negotiation_round")
    private String negotiationRound;

    /**
     * 洽谈地点
     */
    @TableField("location")
    private String location;

    /**
     * 地点类型（ON_SITE现场 MEETING_ROOM会议室 OTHER其他）
     */
    @TableField("location_type")
    private String locationType;

    /**
     * 带看铺位ID列表（JSON数组）
     */
    @TableField("viewing_asset_ids")
    private String viewingAssetIds;

    /**
     * 带看结果（VERY_INTERESTED非常有意向 GENERAL一般 NOT_INTERESTED无意向）
     */
    @TableField("viewing_result")
    private String viewingResult;

    /**
     * 商户现场评价
     */
    @TableField("site_evaluation")
    private String siteEvaluation;

    /**
     * 带看备注
     */
    @TableField("viewing_remark")
    private String viewingRemark;

    /**
     * 带看人
     */
    @TableField("viewing_person")
    private String viewingPerson;

    /**
     * 带看次数
     */
    @TableField("viewing_count")
    private Integer viewingCount;

    /**
     * 参与人员（JSON格式）
     */
    @TableField("participants")
    private String participants;

    /**
     * 洽谈内容
     */
    @TableField("negotiation_content")
    private String negotiationContent;

    /**
     * 商户需求
     */
    @TableField("merchant_requirements")
    private String merchantRequirements;

    /**
     * 我方提议
     */
    @TableField("proposed_solution")
    private String proposedSolution;

    /**
     * 我方报价
     */
    @TableField("our_offer")
    private String ourOffer;

    /**
     * 分歧点
     */
    @TableField("disputes")
    private String disputes;

    /**
     * 达成情况（NONE未达成 PRELIMINARY初步达成 FULL完全达成）
     */
    @TableField("agreement_status")
    private String agreementStatus;

    /**
     * 下一步计划
     */
    @TableField("next_steps")
    private String nextSteps;

    /**
     * 洽谈结果（CONTINUE继续 NEGOTIATE洽谈 SIGN签约 TERMINATE终止）
     */
    @TableField("result")
    private String result;

    /**
     * 成功概率（百分比）
     */
    @TableField("probability")
    private Integer probability;

    /**
     * 洽谈负责人
     */
    @TableField("negotiator")
    private String negotiator;

    /**
     * 跟进日期
     */
    @TableField("follow_up_date")
    private LocalDate followUpDate;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志：0未删除 1已删除
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 商户名称（非数据库字段，查询时填充）
     */
    @TableField(exist = false)
    private String merchantName;

    /**
     * 铺位名称（非数据库字段，查询时填充）
     */
    @TableField(exist = false)
    private String assetName;

    /**
     * 带看铺位名称列表（非数据库字段，查询时填充）
     */
    @TableField(exist = false)
    private List<String> viewingAssetNames;
}
