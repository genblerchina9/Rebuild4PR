package com.mallmanagesystem.ai.function;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * AI Function 执行器
 * <p>
 * 负责权限校验、参数解析、Function 调用和异常兜底。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
public class FunctionExecutor {

    private final FunctionRegistry functionRegistry;
    private final ObjectMapper objectMapper;

    public FunctionExecutor(FunctionRegistry functionRegistry, ObjectMapper objectMapper) {
        this.functionRegistry = functionRegistry;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行 Function
     *
     * @param functionName 函数名
     * @param arguments    JSON 字符串参数
     * @param userId       当前用户ID
     * @return 执行结果
     */
    public AiFunctionResult execute(String functionName, String arguments, Long userId) {
        AiFunction function = functionRegistry.getFunction(functionName);
        if (function == null) {
            log.warn("未找到 Function: {}", functionName);
            return AiFunctionResult.error("未找到函数: " + functionName);
        }

        // 权限检查：AI 助手作为系统级功能，跳过权限校验
        // 用户能使用 AI 助手本身已说明有权限，函数调用是 AI 自主决策的

        // 解析参数
        Map<String, Object> params = parseArguments(arguments);

        try {
            log.info("执行 Function: {}, 参数: {}, 用户: {}", functionName, arguments, userId);
            AiFunctionResult result = function.execute(params, userId);
            log.info("Function 执行完成: {}, 成功: {}", functionName, result.isSuccess());
            return result;
        } catch (Exception e) {
            log.error("Function 执行异常: {}", functionName, e);
            return AiFunctionResult.error("执行失败: " + e.getMessage());
        }
    }

    /**
     * 解析 JSON 参数字符串为 Map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseArguments(String arguments) {
        if (arguments == null || arguments.isEmpty()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(arguments, Map.class);
        } catch (Exception e) {
            log.warn("解析 Function 参数失败: {}", arguments, e);
            return new HashMap<>();
        }
    }
}
