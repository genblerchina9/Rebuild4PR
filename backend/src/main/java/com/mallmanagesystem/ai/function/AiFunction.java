package com.mallmanagesystem.ai.function;

import com.mallmanagesystem.ai.dto.AiFunctionResult;

import java.util.Map;

/**
 * AI Function 接口
 * <p>
 * 所有可供 AI 调用的业务函数都需实现此接口，
 * 并注册为 Spring Bean，由 {@link FunctionRegistry} 自动收集。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
public interface AiFunction {

    /**
     * Function 名称（全局唯一），如 "get_occupancy_rate"
     */
    String getName();

    /**
     * 自然语言描述，供 LLM 理解何时调用此函数
     */
    String getDescription();

    /**
     * JSON Schema 格式的参数定义（OpenAI Function Calling 的 parameters 格式）
     */
    String getParameterSchema();

    /**
     * 执行逻辑
     *
     * @param params 已解析的参数 Map
     * @param userId 当前用户ID，用于数据权限隔离
     * @return 执行结果
     */
    AiFunctionResult execute(Map<String, Object> params, Long userId);

    /**
     * 所需权限（复用现有权限体系），如 "report:asset:ledger"。
     * 返回 null 或空字符串表示无需权限校验。
     */
    String getRequiredPermission();
}
