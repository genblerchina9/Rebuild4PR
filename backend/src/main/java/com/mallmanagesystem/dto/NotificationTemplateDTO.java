package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 通知模板DTO
 */
@Data
public class NotificationTemplateDTO {

    /**
     * 模板标识(全局唯一)
     */
    @NotBlank(message = "模板标识不能为空")
    @Size(max = 100, message = "模板标识长度不能超过100个字符")
    private String templateKey;

    /**
     * 模板名称(显示用)
     */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 100, message = "模板名称长度不能超过100个字符")
    private String templateName;

    /**
     * 通知类型: BUSINESS/APPROVAL/SYSTEM
     */
    @NotBlank(message = "通知类型不能为空")
    private String type;

    /**
     * 标题模板
     */
    @NotBlank(message = "标题模板不能为空")
    @Size(max = 200, message = "标题模板长度不能超过200个字符")
    private String titlePattern;

    /**
     * 内容模板
     */
    @NotBlank(message = "内容模板不能为空")
    @Size(max = 500, message = "内容模板长度不能超过500个字符")
    private String contentPattern;

    /**
     * 链接模板
     */
    @Size(max = 200, message = "链接模板长度不能超过200个字符")
    private String linkPattern;

    /**
     * 收件角色,逗号分隔
     */
    @Size(max = 500, message = "收件角色长度不能超过500个字符")
    private String recipientRoles;

    /**
     * 是否通知创建人
     */
    @NotNull(message = "是否通知创建人不能为空")
    private Boolean notifyCreator;

    /**
     * 优先级: HIGH/NORMAL/LOW
     */
    @NotBlank(message = "优先级不能为空")
    private String priority;

    /**
     * 业务类型
     */
    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    /**
     * 渠道,逗号分隔
     */
    @Size(max = 100, message = "渠道长度不能超过100个字符")
    private String channels;

    /**
     * 描述
     */
    @Size(max = 500, message = "描述长度不能超过500个字符")
    private String description;

    /**
     * 状态: 0停用 1启用
     */
    @NotNull(message = "状态不能为空")
    private Integer status;

    /**
     * 排序
     */
    private Integer sortOrder;
}
