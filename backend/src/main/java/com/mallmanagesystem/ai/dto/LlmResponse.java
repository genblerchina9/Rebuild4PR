package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * LLM响应封装DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmResponse {

    /**
     * 回复内容
     */
    private String content;

    /**
     * 函数调用列表
     */
    private List<FunctionCallItem> functionCalls;

    /**
     * 消耗的总Token数
     */
    private Integer totalTokens;

    /**
     * 使用的模型名称
     */
    private String model;

    /**
     * 是否包含函数调用
     */
    public boolean hasFunctionCalls() {
        return functionCalls != null && !functionCalls.isEmpty();
    }

    /**
     * 函数调用项
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FunctionCallItem {

        /**
         * 函数名称
         */
        private String name;

        /**
         * 函数参数（JSON字符串）
         */
        private String arguments;
    }
}
