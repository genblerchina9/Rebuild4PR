package com.mallmanagesystem.ai.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mallmanagesystem.ai.config.AiProperties;
import com.mallmanagesystem.ai.dto.LlmRequest;
import com.mallmanagesystem.ai.dto.LlmResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI兼容API的LLM客户端实现
 * 支持同步chat和SSE流式chatStream两种调用方式。
 * <p>
 * 适用于所有兼容OpenAI Chat Completions API的服务商（OpenAI、DeepSeek、通义千问等）。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
public class OpenAiCompatibleClient implements LlmClient {

    private final AiProperties aiProperties;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleClient(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
        this.objectMapper = new ObjectMapper();

        AiProperties.LlmConfig config = aiProperties.getLlm();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(config.getConnectTimeout());
        factory.setReadTimeout(config.getReadTimeout());
        // SSE 流式必须关闭缓冲，否则 RestTemplate 会等待完整响应
        factory.setBufferRequestBody(false);
        this.restTemplate = new RestTemplate(factory);
    }

    // ======================== 同步调用 ========================

    @Override
    public LlmResponse chat(LlmRequest request) {
        AiProperties.LlmConfig config = aiProperties.getLlm();
        String url = buildChatUrl(config.getBaseUrl());

        log.info("LLM同步调用开始, model={}, messages={}", request.getModel(), request.getMessages().size());

        try {
            String requestBody = buildRequestBody(request, config, false);
            HttpEntity<String> httpEntity = buildHttpEntity(requestBody, config.getApiKey());

            log.debug("LLM请求体: {}", requestBody);

            ResponseEntity<String> responseEntity = restTemplate.exchange(
                    url, HttpMethod.POST, httpEntity, String.class);

            if (responseEntity.getStatusCode() != HttpStatus.OK) {
                String errorMsg = "LLM调用失败, HTTP状态码: " + responseEntity.getStatusCode();
                if (responseEntity.getBody() != null) {
                    errorMsg += ", 响应: " + responseEntity.getBody();
                }
                log.error(errorMsg);
                // 向上层只抛出安全信息，不泄露 LLM 响应细节
                throw new RuntimeException("AI服务调用失败，请稍后重试");
            }

            LlmResponse response = parseResponse(responseEntity.getBody());
            log.info("LLM同步调用完成, tokens={}, hasFunctionCalls={}",
                    response.getTotalTokens(), response.hasFunctionCalls());
            return response;

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("LLM同步调用异常: {}", e.getMessage(), e);
            throw new RuntimeException("AI服务调用异常，请稍后重试");
        }
    }

    // ======================== 流式调用 ========================

    @Override
    public void chatStream(LlmRequest request, StreamCallback callback) {
        AiProperties.LlmConfig config = aiProperties.getLlm();
        String url = buildChatUrl(config.getBaseUrl());

        log.info("LLM流式调用开始, model={}, messages={}", request.getModel(), request.getMessages().size());

        try {
            String requestBody = buildRequestBody(request, config, true);
            final HttpHeaders headers = buildHttpEntity(requestBody, config.getApiKey()).getHeaders();
            final byte[] bodyBytes = requestBody.getBytes(StandardCharsets.UTF_8);

            log.debug("LLM流式请求体: {}", requestBody);

            restTemplate.execute(url, HttpMethod.POST,
                    requestCallback -> {
                        requestCallback.getHeaders().putAll(headers);
                        requestCallback.getBody().write(bodyBytes);
                    },
                    response -> {
                        doReadStream(response, callback);
                        return null;
                    });

        } catch (Exception e) {
            log.error("LLM流式调用异常: {}", e.getMessage(), e);
            callback.onError(e);
        }
    }

    /**
     * 流式读取SSE响应并回调
     */
    private void doReadStream(ClientHttpResponse response, StreamCallback callback) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.getBody(), StandardCharsets.UTF_8));
        StringBuilder contentBuilder = new StringBuilder();
        List<LlmResponse.FunctionCallItem> functionCalls = new ArrayList<LlmResponse.FunctionCallItem>();
        String functionName = null;
        StringBuilder functionArgsBuilder = new StringBuilder();
        int totalTokens = 0;
        String model = null;

        try {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data: ")) {
                    continue;
                }
                String data = line.substring(6).trim();
                if ("[DONE]".equals(data)) {
                    log.info("LLM流结束收到[DONE], content={}bytes, functionCalls={}",
                            contentBuilder.length(), functionCalls.size());
                    emitComplete(contentBuilder, functionCalls, functionName,
                            functionArgsBuilder, totalTokens, model, callback);
                    return;
                }

                JsonNode eventNode = objectMapper.readTree(data);
                model = getTextNode(eventNode, "model", model);
                JsonNode usageNode = eventNode.get("usage");
                if (usageNode != null && usageNode.has("total_tokens")) {
                    totalTokens = usageNode.get("total_tokens").asInt();
                }

                JsonNode choices = eventNode.get("choices");
                if (choices == null || choices.size() == 0) {
                    continue;
                }
                JsonNode delta = choices.get(0).get("delta");
                if (delta == null) {
                    continue;
                }

                // 日志：打印前5个delta的字段名和content预览，定位内容字段
                lineNum++;
                if (lineNum <= 5) {
                    java.util.Iterator<String> fieldNames = delta.fieldNames();
                    StringBuilder fnames = new StringBuilder();
                    while (fieldNames.hasNext()) {
                        if (fnames.length() > 0) fnames.append(",");
                        fnames.append(fieldNames.next());
                    }
                    String contentPreview = delta.has("content") ? delta.get("content").asText() : "(none)";
                    log.info("LLM delta#{} fields=[{}], content=[{}]", lineNum, fnames,
                            contentPreview.length() > 50 ? contentPreview.substring(0, 50) + "..." : contentPreview);
                }

                // 处理文本内容（仅实际回答，不含推理过程）
                if (delta.has("content") && !delta.get("content").isNull()) {
                    String token = delta.get("content").asText();
                    if (!token.isEmpty()) {
                        contentBuilder.append(token);
                        callback.onToken(token);
                    }
                }

                // 处理 tool_calls（新版格式，优先）
                if (delta.has("tool_calls")) {
                    JsonNode toolCalls = delta.get("tool_calls");
                    for (int i = 0; i < toolCalls.size(); i++) {
                        JsonNode tc = toolCalls.get(i);
                        JsonNode func = tc.get("function");
                        if (func != null) {
                            if (func.has("name") && !func.get("name").isNull()) {
                                if (functionName != null) {
                                    functionCalls.add(LlmResponse.FunctionCallItem.builder()
                                            .name(functionName)
                                            .arguments(functionArgsBuilder.toString())
                                            .build());
                                    functionArgsBuilder = new StringBuilder();
                                }
                                functionName = func.get("name").asText();
                            }
                            if (func.has("arguments") && !func.get("arguments").isNull()) {
                                String argsChunk = func.get("arguments").asText();
                                functionArgsBuilder.append(argsChunk);
                                callback.onFunctionCall(functionName, argsChunk);
                            }
                        }
                    }
                }
                // 处理 function_call（旧版格式，兼容）
                else if (delta.has("function_call")) {
                    JsonNode fc = delta.get("function_call");
                    if (fc.has("name") && !fc.get("name").isNull()) {
                        if (functionName != null) {
                            functionCalls.add(LlmResponse.FunctionCallItem.builder()
                                    .name(functionName)
                                    .arguments(functionArgsBuilder.toString())
                                    .build());
                            functionArgsBuilder = new StringBuilder();
                        }
                        functionName = fc.get("name").asText();
                    }
                    if (fc.has("arguments") && !fc.get("arguments").isNull()) {
                        String argsChunk = fc.get("arguments").asText();
                        functionArgsBuilder.append(argsChunk);
                        callback.onFunctionCall(functionName, argsChunk);
                    }
                }
            }
            // 流关闭但未收到 [DONE]（MiniMax 等模型可能不发送 [DONE]）
            log.info("LLM流结束（未收到[DONE]），已收集 content={}bytes, functionCalls={}",
                    contentBuilder.length(), functionCalls.size());
            emitComplete(contentBuilder, functionCalls, functionName,
                    functionArgsBuilder, totalTokens, model, callback);
        } catch (IOException ioe) {
            log.error("LLM流式读取IO异常: {}", ioe.getMessage(), ioe);
            callback.onError(ioe);
        } catch (Exception e) {
            log.error("LLM流式读取异常: {}", e.getMessage(), e);
            callback.onError(e);
        }
    }

    // ======================== 私有方法 ========================

    /**
     * 构建最终响应并回调 onComplete
     */
    private void emitComplete(StringBuilder contentBuilder,
                              List<LlmResponse.FunctionCallItem> functionCalls,
                              String functionName,
                              StringBuilder functionArgsBuilder,
                              int totalTokens, String model,
                              StreamCallback callback) {
        if (functionName != null) {
            functionCalls.add(LlmResponse.FunctionCallItem.builder()
                    .name(functionName)
                    .arguments(functionArgsBuilder.toString())
                    .build());
        }
        LlmResponse finalResponse = LlmResponse.builder()
                .content(contentBuilder.toString())
                .functionCalls(functionCalls.isEmpty() ? null : functionCalls)
                .totalTokens(totalTokens)
                .model(model)
                .build();
        callback.onComplete(finalResponse);
    }

    /**
     * 构建OpenAI Chat Completions的请求URL
     */
    private String buildChatUrl(String baseUrl) {
        if (baseUrl.endsWith("/")) {
            return baseUrl + "chat/completions";
        }
        return baseUrl + "/chat/completions";
    }

    /**
     * 构建请求JSON
     */
    private String buildRequestBody(LlmRequest request, AiProperties.LlmConfig config, boolean stream) {
        try {
            ObjectNode root = objectMapper.createObjectNode();

            // model: 优先使用请求中指定的，否则使用配置默认
            String model = request.getModel() != null ? request.getModel() : config.getModel();
            root.put("model", model);
            root.put("stream", stream);

            // messages — tool_calls 等字段需要作为 JSON 节点而非字符串
            ArrayNode messagesNode = objectMapper.createArrayNode();
            for (java.util.Map<String, String> msg : request.getMessages()) {
                ObjectNode msgNode = objectMapper.createObjectNode();
                for (java.util.Map.Entry<String, String> entry : msg.entrySet()) {
                    String key = entry.getKey();
                    String val = entry.getValue();
                    if ("tool_calls".equals(key) && val != null && val.startsWith("[")) {
                        msgNode.set(key, objectMapper.readTree(val));
                    } else {
                        msgNode.put(key, val);
                    }
                }
                messagesNode.add(msgNode);
            }
            root.set("messages", messagesNode);

            // tools（如果有，新版 Function Calling 格式）
            if (request.getTools() != null && !request.getTools().isEmpty()) {
                ArrayNode toolsNode = objectMapper.createArrayNode();
                for (java.util.Map<String, Object> tool : request.getTools()) {
                    String toolJson = objectMapper.writeValueAsString(tool);
                    JsonNode toolNode = objectMapper.readTree(toolJson);
                    toolsNode.add(toolNode);
                }
                root.set("tools", toolsNode);
                root.put("tool_choice", "auto");
            }

            // temperature
            Double temperature = request.getTemperature() != null ? request.getTemperature() : config.getTemperature();
            root.put("temperature", temperature);

            // max_tokens
            Integer maxTokens = request.getMaxTokens() != null ? request.getMaxTokens() : config.getMaxTokens();
            root.put("max_tokens", maxTokens);

            // MiniMax 思考型模型：分离推理内容，避免思考过程混入 content
            if (config.isReasoningSplit()) {
                root.put("reasoning_split", true);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new RuntimeException("AI请求构建失败", e);
        }
    }

    /**
     * 构建带认证头的HTTP实体
     */
    private HttpEntity<String> buildHttpEntity(String body, String apiKey) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);
        headers.set("Accept", "text/event-stream");
        return new HttpEntity<String>(body, headers);
    }

    /**
     * 解析同步响应JSON
     */
    private LlmResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            LlmResponse.LlmResponseBuilder builder = LlmResponse.builder();

            // model
            if (root.has("model")) {
                builder.model(root.get("model").asText());
            }

            // usage.total_tokens
            JsonNode usage = root.get("usage");
            if (usage != null && usage.has("total_tokens")) {
                builder.totalTokens(usage.get("total_tokens").asInt());
            }

            // choices[0].message
            JsonNode choices = root.get("choices");
            if (choices != null && choices.size() > 0) {
                JsonNode message = choices.get(0).get("message");
                if (message != null) {
                    // content
                    if (message.has("content") && !message.get("content").isNull()) {
                        builder.content(message.get("content").asText());
                    }

                    // tool_calls（新版格式，优先）
                    if (message.has("tool_calls") && !message.get("tool_calls").isNull()) {
                        JsonNode toolCalls = message.get("tool_calls");
                        List<LlmResponse.FunctionCallItem> functionCalls = new ArrayList<LlmResponse.FunctionCallItem>();
                        for (int i = 0; i < toolCalls.size(); i++) {
                            JsonNode tc = toolCalls.get(i);
                            JsonNode func = tc.get("function");
                            if (func != null) {
                                String name = func.has("name") ? func.get("name").asText() : null;
                                String arguments = func.has("arguments") ? func.get("arguments").asText() : null;
                                functionCalls.add(LlmResponse.FunctionCallItem.builder()
                                        .name(name)
                                        .arguments(arguments)
                                        .build());
                            }
                        }
                        if (!functionCalls.isEmpty()) {
                            builder.functionCalls(functionCalls);
                        }
                    }
                    // function_call（旧版格式，兼容）
                    else if (message.has("function_call") && !message.get("function_call").isNull()) {
                        JsonNode fc = message.get("function_call");
                        String name = fc.has("name") ? fc.get("name").asText() : null;
                        String arguments = fc.has("arguments") ? fc.get("arguments").asText() : null;
                        List<LlmResponse.FunctionCallItem> functionCalls = new ArrayList<LlmResponse.FunctionCallItem>();
                        functionCalls.add(LlmResponse.FunctionCallItem.builder()
                                .name(name)
                                .arguments(arguments)
                                .build());
                        builder.functionCalls(functionCalls);
                    }
                }
            }

            return builder.build();
        } catch (Exception e) {
            log.error("解析LLM响应失败: {}, 原始响应: {}", e.getMessage(), responseBody, e);
            throw new RuntimeException("AI响应解析失败", e);
        }
    }

    /**
     * 安全读取文本节点，优先使用新值，fallback到旧值
     */
    private String getTextNode(JsonNode node, String field, String fallback) {
        if (node.has(field) && !node.get(field).isNull()) {
            return node.get(field).asText();
        }
        return fallback;
    }
}
