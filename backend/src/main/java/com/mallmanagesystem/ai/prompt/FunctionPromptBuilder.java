package com.mallmanagesystem.ai.prompt;

import com.mallmanagesystem.ai.dto.LlmRequest;
import com.mallmanagesystem.ai.function.FunctionRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class FunctionPromptBuilder {

    private final FunctionRegistry functionRegistry;
    private final SystemPromptBuilder systemPromptBuilder;

    /**
     * 构建完整的 LLM 请求
     * @param systemPrompt System Prompt
     * @param historyMessages 历史消息列表 [{role, content}, ...]
     * @param userMessage 当前用户消息
     * @param model 模型名称
     * @param temperature 温度
     * @param maxTokens 最大 token 数
     * @param stream 是否流式
     * @return LlmRequest
     */
    public LlmRequest buildRequest(String systemPrompt,
                                    List<Map<String, String>> historyMessages,
                                    String userMessage,
                                    String model,
                                    Double temperature,
                                    Integer maxTokens,
                                    boolean stream) {
        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();

        // History messages（可能已包含 system message，避免重复）
        boolean hasSystemMessage = false;
        if (historyMessages != null && !historyMessages.isEmpty()) {
            String firstRole = historyMessages.get(0).get("role");
            hasSystemMessage = "system".equals(firstRole);
            messages.addAll(historyMessages);
        }

        // 仅当历史中没有 system message 时才添加
        if (!hasSystemMessage && systemPrompt != null) {
            Map<String, String> systemMsg = new HashMap<String, String>();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);
            messages.add(0, systemMsg);
        }

        // 仅当 userMessage 非空时才追加（Function Calling 回填场景 userMessage 为 null）
        if (userMessage != null) {
            Map<String, String> userMsg = new HashMap<String, String>();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);
            messages.add(userMsg);
        }

        return LlmRequest.builder()
                .messages(messages)
                .tools(functionRegistry.buildToolDefinitions())
                .model(model)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .stream(stream)
                .build();
    }

    /**
     * 构建 Tool Calling 回填后的 messages
     * 在原有 messages 基础上追加 assistant 的 tool_calls 和 tool 的返回结果
     */
    public List<Map<String, String>> buildFunctionCallMessages(
            List<Map<String, String>> originalMessages,
            String functionName,
            String functionArguments,
            String functionResult) {

        List<Map<String, String>> messages = new ArrayList<Map<String, String>>(originalMessages);

        // Assistant 的 tool_calls 消息
        // arguments 必须是字符串类型（JSON 转义），不能是裸 JSON 对象
        String escapedArgs = functionArguments;
        if (functionArguments != null && !functionArguments.startsWith("\"")) {
            try {
                escapedArgs = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(functionArguments);
            } catch (Exception e) {
                escapedArgs = "\"" + functionArguments.replace("\"", "\\\"") + "\"";
            }
        }
        Map<String, String> assistantMsg = new HashMap<String, String>();
        assistantMsg.put("role", "assistant");
        assistantMsg.put("content", "");
        assistantMsg.put("tool_calls", "[{\"id\":\"call_1\",\"type\":\"function\",\"function\":{\"name\":\""
                + functionName + "\",\"arguments\":" + escapedArgs + "}}]");
        messages.add(assistantMsg);

        // Tool 返回结果
        Map<String, String> toolMsg = new HashMap<String, String>();
        toolMsg.put("role", "tool");
        toolMsg.put("tool_call_id", "call_1");
        toolMsg.put("content", functionResult);
        messages.add(toolMsg);

        return messages;
    }
}
