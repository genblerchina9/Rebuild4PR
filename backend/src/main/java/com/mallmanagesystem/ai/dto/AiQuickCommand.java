package com.mallmanagesystem.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI快捷指令DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiQuickCommand {

    /**
     * 显示标签
     */
    private String label;

    /**
     * 提示词内容
     */
    private String prompt;

    /**
     * 图标名称
     */
    private String icon;
}
