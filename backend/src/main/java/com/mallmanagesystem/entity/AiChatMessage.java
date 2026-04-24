package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI对话消息实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("ai_chat_message")
public class AiChatMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消息ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 会话ID
     */
    @TableField("session_id")
    private Long sessionId;

    /**
     * 角色：user/assistant/system
     */
    @TableField("role")
    private String role;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;

    /**
     * 调用的Function列表(JSON)
     */
    @TableField("function_calls")
    private String functionCalls;

    /**
     * 消耗的Token数
     */
    @TableField("tokens_used")
    private Integer tokensUsed;

    /**
     * 使用的模型
     */
    @TableField("model")
    private String model;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
