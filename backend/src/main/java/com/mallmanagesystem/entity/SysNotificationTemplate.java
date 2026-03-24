package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知模板配置实体
 */
@Data
@TableName("sys_notification_template")
public class SysNotificationTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 模板标识(全局唯一) */
    @TableField("template_key")
    private String templateKey;

    /** 模板名称(显示用) */
    @TableField("template_name")
    private String templateName;

    /** 通知类型: BUSINESS/APPROVAL/SYSTEM */
    @TableField("type")
    private String type;

    /** 标题模板 */
    @TableField("title_pattern")
    private String titlePattern;

    /** 内容模板 */
    @TableField("content_pattern")
    private String contentPattern;

    /** 链接模板 */
    @TableField("link_pattern")
    private String linkPattern;

    /** 收件角色,逗号分隔 */
    @TableField("recipient_roles")
    private String recipientRoles;

    /** 是否通知创建人 */
    @TableField("notify_creator")
    private Boolean notifyCreator;

    /** 优先级: HIGH/NORMAL/LOW */
    @TableField("priority")
    private String priority;

    /** 业务类型 */
    @TableField("biz_type")
    private String bizType;

    /** 渠道,逗号分隔 */
    @TableField("channels")
    private String channels;

    /** 描述 */
    @TableField("description")
    private String description;

    /** 状态: 0停用 1启用 */
    @TableField("status")
    private Integer status;

    /** 系统内置(不可删) */
    @TableField("is_system")
    private Boolean isSystem;

    /** 排序 */
    @TableField("sort_order")
    private Integer sortOrder;

    @TableField("create_by")
    private String createBy;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_by")
    private String updateBy;

    @TableField("update_time")
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    @TableField("deleted")
    @TableLogic
    private Integer deleted;
}
