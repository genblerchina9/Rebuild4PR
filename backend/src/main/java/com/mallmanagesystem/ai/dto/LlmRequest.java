package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * LLM请求封装DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmRequest {

    /**
     * 消息列表（role + content）
     */
    private List<Map<String, String>> messages;

    /**
     * 可调用的函数定义列表（tools 格式）
     */
    private List<Map<String, Object>> tools;

    /**
     * 模型名称
     */
    private String model;

    /**
     * 温度参数（控制随机性）
     */
    private Double temperature;

    /**
     * 最大生成Token数
     */
    private Integer maxTokens;

    /**
     * 是否流式输出
     */
    private boolean stream;
}
