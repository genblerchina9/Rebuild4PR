package com.mallmanagesystem.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知模板VO
 */
@Data
public class NotificationTemplateVO {

    private Long id;

    /** 模板标识 */
    private String templateKey;

    /** 模板名称 */
    private String templateName;

    /** 通知类型 */
    private String type;

    /** 标题模板 */
    private String titlePattern;

    /** 内容模板 */
    private String contentPattern;

    /** 链接模板 */
    private String linkPattern;

    /** 收件角色 */
    private String recipientRoles;

    /** 是否通知创建人 */
    private Boolean notifyCreator;

    /** 优先级 */
    private String priority;

    /** 业务类型 */
    private String bizType;

    /** 渠道 */
    private String channels;

    /** 描述 */
    private String description;

    /** 状态 */
    private Integer status;

    /** 系统内置 */
    private Boolean isSystem;

    /** 排序 */
    private Integer sortOrder;

    /** 创建人 */
    private String createBy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新人 */
    private String updateBy;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
