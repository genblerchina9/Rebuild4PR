package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI函数调用DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiFunctionCall {

    /**
     * 函数名称
     */
    private String name;

    /**
     * 函数参数（JSON字符串）
     */
    private String arguments;

    /**
     * 函数执行结果
     */
    private String result;

    /**
     * 是否执行成功
     */
    private boolean success;
}
