package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工单主实体
 *
 * @author system
 * @since 2026-03-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wo_work_order")
public class WorkOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 组织ID（数据权限隔离用，新增时由 MetaObjectHandler 自动填充） */
    @TableField(value = "org_id", fill = FieldFill.INSERT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    /** 工单编号 */
    @TableField("order_no")
    private String orderNo;

    /** 工单类型: REPAIR/INSPECTION/OTHER */
    @TableField("order_type")
    private String orderType;

    /** 子类型 */
    @TableField("subtype")
    private String subtype;

    /** 标题 */
    @TableField("title")
    private String title;

    /** 问题描述 */
    @TableField("description")
    private String description;

    /** 优先级: URGENT/HIGH/NORMAL/LOW */
    @TableField("priority")
    private String priority;

    /** 工单状态 */
    @TableField("status")
    private String status;

    /** 来源: INTERNAL/MERCHANT/PUBLIC */
    @TableField("source")
    private String source;

    /** 楼栋ID */
    @TableField("building_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long buildingId;

    /** 楼层ID */
    @TableField("floor_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;

    /** 铺位ID */
    @TableField("shop_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long shopId;

    /** 具体位置描述 */
    @TableField("location_desc")
    private String locationDesc;

    /** 商户ID */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /** 合同ID */
    @TableField("contract_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long contractId;

    /** 装修记录ID */
    @TableField("renovation_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long renovationId;

    /** 创建人ID */
    @TableField("creator_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long creatorId;

    /** 创建人姓名 */
    @TableField("creator_name")
    private String creatorName;

    /** 创建人手机号 */
    @TableField("creator_phone")
    private String creatorPhone;

    /** 当前处理人ID */
    @TableField("assigned_to")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assignedTo;

    /** 当前处理人姓名 */
    @TableField("assigned_name")
    private String assignedName;

    /** 指派部门ID */
    @TableField("assigned_dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long assignedDeptId;

    /** 截止时间 */
    @TableField("deadline")
    private LocalDateTime deadline;

    /** 派单时间 */
    @TableField("assigned_at")
    private LocalDateTime assignedAt;

    /** 接单时间 */
    @TableField("accepted_at")
    private LocalDateTime acceptedAt;

    /** 完成时间 */
    @TableField("completed_at")
    private LocalDateTime completedAt;

    /** 关闭时间 */
    @TableField("closed_at")
    private LocalDateTime closedAt;

    /** 图片URL列表(JSON数组) */
    @TableField("images")
    private String images;

    /** 审批流程实例ID */
    @TableField("approval_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long approvalInstanceId;

    /** 审批状态 */
    @TableField("approval_status")
    private String approvalStatus;

    /** 查询码(匿名工单) */
    @TableField("query_code")
    private String queryCode;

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

    /** 逻辑删除 */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    // ========== 非数据库字段 ==========

    /** 商户名称 */
    @TableField(exist = false)
    private String merchantName;

    /** 铺位名称 */
    @TableField(exist = false)
    private String shopName;

    /** 楼栋名称 */
    @TableField(exist = false)
    private String buildingName;

    /** 楼层名称 */
    @TableField(exist = false)
    private String floorName;

    /** 指派部门名称 */
    @TableField(exist = false)
    private String assignedDeptName;
}
