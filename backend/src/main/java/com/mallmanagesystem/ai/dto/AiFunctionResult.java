package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * AI函数执行结果DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiFunctionResult {

    /**
     * 是否执行成功
     */
    private boolean success;

    /**
     * 返回数据
     */
    private Map<String, Object> data;

    /**
     * 错误信息
     */
    private String error;

    /**
     * 构建成功结果
     */
    public static AiFunctionResult success(Map<String, Object> data) {
        return AiFunctionResult.builder()
                .success(true)
                .data(data)
                .build();
    }

    /**
     * 构建失败结果
     */
    public static AiFunctionResult error(String error) {
        return AiFunctionResult.builder()
                .success(false)
                .error(error)
                .build();
    }
}
