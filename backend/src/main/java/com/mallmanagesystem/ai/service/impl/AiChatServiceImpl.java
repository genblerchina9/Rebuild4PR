package com.mallmanagesystem.ai.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.ai.config.AiProperties;
import com.mallmanagesystem.ai.dto.*;
import com.mallmanagesystem.ai.function.FunctionExecutor;
import com.mallmanagesystem.ai.function.FunctionRegistry;
import com.mallmanagesystem.ai.llm.LlmClient;
import com.mallmanagesystem.ai.prompt.FunctionPromptBuilder;
import com.mallmanagesystem.ai.prompt.SystemPromptBuilder;
import com.mallmanagesystem.ai.service.AiChatService;
import com.mallmanagesystem.ai.service.AiSessionService;
import com.mallmanagesystem.entity.AiChatMessage;
import com.mallmanagesystem.entity.AiChatSession;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PreDestroy;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AI对话编排服务实现
 * <p>
 * 核心职责：
 * 1. 管理会话（创建/获取）
 * 2. 构建 System Prompt（注入用户角色+可用函数列表）
 * 3. Function Calling 循环（最多3轮）
 * 4. 消息持久化
 * 5. SSE 流式输出
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatServiceImpl implements AiChatService {

    private final LlmClient llmClient;
    private final FunctionRegistry functionRegistry;
    private final FunctionExecutor functionExecutor;
    private final AiSessionService sessionService;
    private final SystemPromptBuilder systemPromptBuilder;
    private final FunctionPromptBuilder functionPromptBuilder;
    private final AiProperties properties;
    private final ObjectMapper objectMapper;

    private final ExecutorService executorService = Executors.newCachedThreadPool();

    /**
     * Function Calling 最大循环轮数
     */
    private static final int MAX_FUNCTION_ROUNDS = 3;

    /**
     * flattenToText 展示常见字段的中文标签（英文 key -> 中文标签）。
     * 用于 bypass LLM 时把函数返回的原始字段名换成用户友好的中文。
     */
    private static final Map<String, String> FIELD_LABELS;
    /**
     * flattenToText 展示时跳过的字段：内部 ID、布局数据等对用户无意义的字段。
     */
    private static final Set<String> SKIP_FIELDS;
    /**
     * 列表超过该阈值时截断展示，避免海量数据刷屏（如几百个铺位）。
     */
    private static final int MAX_LIST_ITEMS_DISPLAY = 15;

    static {
        Map<String, String> labels = new HashMap<String, String>();
        // 铺位/资产
        labels.put("shopCode", "铺位编号");
        labels.put("shopName", "铺位名称");
        labels.put("shopType", "铺位类型");
        labels.put("status", "状态");
        labels.put("plannedBusiness", "规划业态");
        labels.put("floorName", "楼层");
        labels.put("buildingName", "楼宇");
        labels.put("floors", "楼层列表");
        labels.put("floorCount", "楼层数");
        labels.put("shops", "铺位列表");
        // 面积
        labels.put("area", "建筑面积(㎡)");
        labels.put("rentableArea", "可租面积(㎡)");
        labels.put("totalArea", "总面积(㎡)");
        labels.put("rentedArea", "已租面积(㎡)");
        // 数量
        labels.put("total", "总数");
        labels.put("totalShops", "总铺位数");
        labels.put("rentedShops", "已租铺位数");
        labels.put("rented", "已租");
        labels.put("vacant", "空置");
        labels.put("reserved", "预留");
        labels.put("count", "数量");
        // 比率
        labels.put("rate", "出租率");
        labels.put("ratePercent", "出租率(%)");
        labels.put("occupancyRate", "出租率");
        // 商户/销售
        labels.put("merchantName", "商户");
        labels.put("merchantCode", "商户编号");
        labels.put("totalAmount", "销售额(元)");
        labels.put("totalQuantity", "销售数量");
        labels.put("rank", "排名");
        labels.put("period", "月份");
        // 合同/账单
        labels.put("contractNo", "合同编号");
        labels.put("contractName", "合同名称");
        labels.put("billNo", "账单编号");
        labels.put("billAmount", "账单金额(元)");
        labels.put("paidAmount", "已付金额(元)");
        labels.put("unpaidAmount", "未付金额(元)");
        labels.put("startDate", "开始日期");
        labels.put("endDate", "结束日期");
        labels.put("dueDate", "到期日期");
        FIELD_LABELS = Collections.unmodifiableMap(labels);

        Set<String> skip = new HashSet<String>(Arrays.asList(
                "id", "merchantId", "shopId", "floorId", "buildingId",
                "contractId", "billId", "position", "deleted", "createdAt", "updatedAt"
        ));
        SKIP_FIELDS = Collections.unmodifiableSet(skip);
    }

    private static String labelOf(String key) {
        String label = FIELD_LABELS.get(key);
        return label != null ? label : key;
    }

    // =================== 同步对话 ===================

    @Override
    public AiChatResponse chat(Long userId, Long sessionId, String content) {
        try {
            // 1. 会话管理
            AiChatSession session = resolveSession(userId, sessionId, content);
            Long sid = session.getId();

            // 2. 保存用户消息
            sessionService.addUserMessage(sid, content);

            // 3. 构建 System Prompt
            String userRoles = getUserRoles();
            String userDept = getUserDept();
            String systemPrompt = systemPromptBuilder.buildSystemPrompt(userRoles, userDept);

            // 4. 加载历史消息并转换为 Map 格式
            List<AiChatMessage> history = sessionService.getSessionHistory(sid, userId);
            List<Map<String, String>> historyMessages = convertHistory(history);

            // 5. Function Calling 循环
            String replyContent;
            List<String> functionCallRecords = new ArrayList<String>();
            int totalTokens = 0;
            String usedModel = properties.getLlm().getModel();

            // 首轮用完整的 history + 当前 user message
            List<Map<String, String>> currentMessages = historyMessages;
            String currentUserMessage = content;

            LlmResponse llmResponse = null;

            for (int round = 0; round < MAX_FUNCTION_ROUNDS; round++) {
                // 构建请求
                LlmRequest request = functionPromptBuilder.buildRequest(
                        systemPrompt,
                        currentMessages,
                        currentUserMessage,
                        properties.getLlm().getModel(),
                        properties.getLlm().getTemperature(),
                        properties.getLlm().getMaxTokens(),
                        false
                );

                // 调用 LLM
                llmResponse = llmClient.chat(request);
                if (llmResponse == null) {
                    log.warn("LLM 返回 null，userId={}, round={}", userId, round);
                    return AiChatResponse.error("AI服务暂不可用，请稍后重试");
                }

                // 累加 token
                if (llmResponse.getTotalTokens() != null) {
                    totalTokens += llmResponse.getTotalTokens();
                }
                if (llmResponse.getModel() != null) {
                    usedModel = llmResponse.getModel();
                }

                // 无 function call，直接回答
                if (!llmResponse.hasFunctionCalls()) {
                    break;
                }

                // 处理 Function Calls，回填结果后继续循环
                log.info("LLM 返回 {} 个 Function Call，round={}", llmResponse.getFunctionCalls().size(), round);
                for (LlmResponse.FunctionCallItem call : llmResponse.getFunctionCalls()) {
                    // 执行 Function
                    AiFunctionResult result = functionExecutor.execute(
                            call.getName(), call.getArguments(), userId
                    );

                    // 记录调用信息
                    functionCallRecords.add(
                            String.format("{\"name\":\"%s\",\"success\":%b}",
                                    call.getName(), result.isSuccess())
                    );

                    // 序列化结果（格式化为可读文本，避免 LLM 模板渲染产生 [object Object]）
                    String resultJson = formatFunctionResult(result);

                    // 回填到 messages 中
                    currentMessages = functionPromptBuilder.buildFunctionCallMessages(
                            request.getMessages(), call.getName(), call.getArguments(), resultJson
                    );
                }

                // 后续轮次不再追加独立 user message（已包含在 messages 中）
                currentUserMessage = null;
            }

            // 6. 获取最终回复
            replyContent = (llmResponse != null && llmResponse.getContent() != null)
                    ? llmResponse.getContent()
                    : "抱歉，我无法处理您的请求。";

            // 7. 保存 AI 回复
            String functionCallsJson = functionCallRecords.isEmpty()
                    ? null
                    : "[" + joinStrings(functionCallRecords, ",") + "]";

            sessionService.addAssistantMessage(
                    sid, replyContent, functionCallsJson, totalTokens, usedModel
            );

            return AiChatResponse.message(replyContent);

        } catch (Exception e) {
            log.error("AI对话异常，userId={}, error={}", userId, e.getMessage(), e);
            return AiChatResponse.error("AI服务异常，请稍后重试");
        }
    }

    // =================== SSE 流式对话 ===================

    @Override
    public SseEmitter chatStream(Long userId, Long sessionId, String content) {
        SseEmitter emitter = new SseEmitter(300000L); // 5分钟超时（MiniMax M2.5 思考型模型需要更长）

        emitter.onCompletion(() -> log.debug("SSE 连接完成，userId={}", userId));
        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时，userId={}", userId);
            emitter.complete();
        });
        emitter.onError(ex -> log.warn("SSE 连接异常，userId={}, error={}", userId, ex.getMessage()));

        executorService.submit(() -> {
            try {
                doChatStream(userId, sessionId, content, emitter);
            } catch (Exception e) {
                log.error("SSE 流式对话异常，userId={}", userId, e);
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("AI服务异常，请稍后重试"));
                } catch (IOException ignored) {
                    // 忽略，连接可能已关闭
                }
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    /**
     * 流式对话核心逻辑
     */
    private void doChatStream(Long userId, Long sessionId, String content, SseEmitter emitter) throws Exception {
        // 1. 会话管理
        AiChatSession session = resolveSession(userId, sessionId, content);
        Long sid = session.getId();

        // 2. 保存用户消息
        sessionService.addUserMessage(sid, content);

        // 3. 构建 System Prompt
        String systemPrompt = systemPromptBuilder.buildSystemPrompt(getUserRoles(), getUserDept());

        // 4. 加载历史消息
        List<AiChatMessage> history = sessionService.getSessionHistory(sid, userId);
        List<Map<String, String>> historyMessages = convertHistory(history);

        // 5. 构建请求
        LlmRequest request = functionPromptBuilder.buildRequest(
                systemPrompt,
                historyMessages,
                content,
                properties.getLlm().getModel(),
                properties.getLlm().getTemperature(),
                properties.getLlm().getMaxTokens(),
                true
        );

        // 6. 流式调用 LLM
        final StringBuilder contentBuilder = new StringBuilder();
        final List<String> functionCallRecords = new ArrayList<String>();
        final int[] totalTokens = {0};

        llmClient.chatStream(request, new LlmClient.StreamCallback() {
            @Override
            public void onToken(String token) {
                contentBuilder.append(token);
                try {
                    String json = objectMapper.writeValueAsString(token);
                    emitter.send(SseEmitter.event()
                            .name("token")
                            .data(json));
                } catch (Exception e) {
                    log.warn("SSE 发送 token 失败: {}", e.getMessage());
                }
            }

            @Override
            public void onFunctionCall(String name, String arguments) {
                // 流式中收到 function call 时记录
                log.info("流式 Function Call: name={}", name);
            }

            @Override
            public void onComplete(LlmResponse response) {
                log.info("SSE onComplete 回调: content={}bytes, hasFC={}, response={}",
                        contentBuilder.length(),
                        response != null && response.hasFunctionCalls(),
                        response != null ? "exists" : "null");
                if (response != null) {
                    if (response.getTotalTokens() != null) {
                        totalTokens[0] = response.getTotalTokens();
                    }

                    // 如果有 function call，执行并再次调用
                    if (response.hasFunctionCalls()) {
                        handleStreamFunctionCalls(userId, sid, systemPrompt, request,
                                response, functionCallRecords, totalTokens, emitter);
                        return;
                    }
                }

                // 无 function call，直接完成
                String replyContent = contentBuilder.length() > 0
                        ? contentBuilder.toString()
                        : (response != null ? response.getContent() : "抱歉，我无法处理您的请求。");

                finishStreamSession(sid, replyContent, functionCallRecords, totalTokens[0]);
                safeSendDone(emitter, replyContent);
                emitter.complete();
            }

            @Override
            public void onError(Exception e) {
                log.error("LLM 流式回调异常", e);
                String errorMsg = contentBuilder.length() > 0
                        ? contentBuilder.toString()
                        : "AI服务异常，请稍后重试";

                finishStreamSession(sid, errorMsg, functionCallRecords, totalTokens[0]);
                safeSendDone(emitter, errorMsg);
                emitter.complete();
            }
        });
    }

    /**
     * 处理流式场景下的 Function Calling
     * 执行函数后用 user 角色消息传递结果（绕过 MiniMax 对 tool role 的 [object Object] bug），再调用 LLM 获取最终回答
     */
    private void handleStreamFunctionCalls(Long userId, Long sid, String systemPrompt,
                                           LlmRequest originalRequest, LlmResponse response,
                                           List<String> functionCallRecords, int[] totalTokens,
                                           SseEmitter emitter) {
        try {
            List<Map<String, String>> currentMessages = new ArrayList<Map<String, String>>(originalRequest.getMessages());

            // 收集所有函数结果的格式化文本，作为 [object Object] 异常时的 fallback 展示
            final StringBuilder combinedResultText = new StringBuilder();

            for (LlmResponse.FunctionCallItem call : response.getFunctionCalls()) {
                log.info("执行函数: name={}, userId={}", call.getName(), userId);
                // 通知前端正在查询数据
                safeSendEvent(emitter, "status", "正在查询数据...");

                AiFunctionResult result = functionExecutor.execute(
                        call.getName(), call.getArguments(), userId
                );

                log.info("函数执行完成: name={}, success={}", call.getName(), result.isSuccess());

                functionCallRecords.add(
                        String.format("{\"name\":\"%s\",\"success\":%b}",
                                call.getName(), result.isSuccess())
                );

                String resultText = formatFunctionResult(result);
                if (combinedResultText.length() > 0) {
                    combinedResultText.append("\n\n");
                }
                combinedResultText.append(resultText);

                // 用 user 角色传递函数结果（历史上用于绕过 MiniMax-M2.5 的 tool role bug；对 GLM-4.5 也兼容）
                Map<String, String> resultMsg = new HashMap<String, String>();
                resultMsg.put("role", "user");
                resultMsg.put("content", "查询结果如下，请基于数据做简洁的归纳分析（总体情况、关键指标、异常项），不要逐条罗列明细：\n" + resultText);
                currentMessages.add(resultMsg);
            }

            // 通知前端正在生成回答
            safeSendEvent(emitter, "status", "正在生成回答...");

            // 同步调用获取最终回答（不带 tools，避免 MiniMax 推理时将数据还原为对象导致 [object Object]）
            LlmRequest followUpRequest = functionPromptBuilder.buildRequest(
                    systemPrompt,
                    currentMessages,
                    null,
                    properties.getLlm().getModel(),
                    properties.getLlm().getTemperature(),
                    properties.getLlm().getMaxTokens(),
                    true
            );
            followUpRequest.setTools(null);

            log.info("Follow-up LLM 调用开始, model={}", properties.getLlm().getModel());

            final StringBuilder followUpContent = new StringBuilder();

            llmClient.chatStream(followUpRequest, new LlmClient.StreamCallback() {
                final int[] tokenCount = {0};
                @Override
                public void onToken(String token) {
                    followUpContent.append(token);
                    tokenCount[0]++;
                    try {
                        emitter.send(SseEmitter.event().name("token").data(objectMapper.writeValueAsString(token)));
                    } catch (IOException e) {
                        log.warn("SSE 发送 follow-up token 失败: #{} {}bytes, err={}",
                                tokenCount[0], token.length(), e.getMessage());
                    }
                }

                @Override
                public void onFunctionCall(String name, String arguments) {
                    log.info("Follow-up Function Call: name={}", name);
                }

                @Override
                public void onComplete(LlmResponse resp) {
                    log.info("Follow-up LLM 调用完成, tokens sent={}, content={}bytes, respContent={}bytes",
                            tokenCount[0], followUpContent.length(),
                            resp != null && resp.getContent() != null ? resp.getContent().length() : 0);
                    String replyContent = followUpContent.length() > 0
                            ? followUpContent.toString()
                            : (resp != null ? resp.getContent() : "操作已完成");

                    // Fallback: 嵌套对象列表已在上游早 return 绕过；此处保留作为最后一道防御性兜底
                    if (replyContent.contains("[object Object]") && combinedResultText.length() > 0) {
                        log.warn("MiniMax 输出包含 [object Object]，使用原始格式化数据 fallback");
                        replyContent = combinedResultText.toString();
                    }

                    if (resp != null && resp.getTotalTokens() != null) {
                        totalTokens[0] += resp.getTotalTokens();
                    }

                    finishStreamSession(sid, replyContent, functionCallRecords, totalTokens[0]);
                    safeSendDone(emitter, replyContent);
                    emitter.complete();
                }

                @Override
                public void onError(Exception e) {
                    log.error("Follow-up LLM 流式回调异常", e);
                    String replyContent = followUpContent.length() > 0
                            ? followUpContent.toString()
                            : "操作已完成，但生成回复时出现异常";

                    finishStreamSession(sid, replyContent, functionCallRecords, totalTokens[0]);
                    safeSendDone(emitter, replyContent);
                    emitter.complete();
                }
            });

        } catch (Exception e) {
            log.error("处理流式 Function Call 异常", e);
            safeSendDone(emitter, "处理函数调用时出现异常");
            emitter.complete();
        }
    }

    // =================== 辅助方法 ===================

    /**
     * 获取/创建会话
     */
    private AiChatSession resolveSession(Long userId, Long sessionId, String firstMessage) {
        if (sessionId == null) {
            return sessionService.createSession(userId, firstMessage);
        }
        AiChatSession session = sessionService.getSession(sessionId);
        if (session == null) {
            log.warn("会话不存在，创建新会话，sessionId={}, userId={}", sessionId, userId);
            return sessionService.createSession(userId, firstMessage);
        }
        // 验证会话归属
        if (!userId.equals(session.getUserId())) {
            log.warn("会话归属不匹配，sessionId={}, userId={}, sessionUserId={}",
                    sessionId, userId, session.getUserId());
            return sessionService.createSession(userId, firstMessage);
        }
        return session;
    }

    /**
     * 将 AiChatMessage 列表转换为 LLM 需要的 messages 格式
     */
    private List<Map<String, String>> convertHistory(List<AiChatMessage> messages) {
        List<Map<String, String>> result = new ArrayList<Map<String, String>>();
        if (messages == null) {
            return result;
        }
        int maxHistory = properties.getSession().getMaxHistory();
        int start = Math.max(0, messages.size() - maxHistory);
        for (int i = start; i < messages.size(); i++) {
            AiChatMessage msg = messages.get(i);
            Map<String, String> map = new HashMap<String, String>();
            map.put("role", msg.getRole());
            map.put("content", msg.getContent() != null ? msg.getContent() : "");
            result.add(map);
        }
        return result;
    }

    /**
     * 获取当前用户角色（逗号分隔）
     */
    private String getUserRoles() {
        List<String> roles = SecurityUtils.getCurrentUserRoles();
        if (roles == null || roles.isEmpty()) {
            return "普通用户";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < roles.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(roles.get(i));
        }
        return sb.toString();
    }

    /**
     * 获取当前用户部门
     */
    private String getUserDept() {
        String orgName = SecurityUtils.getCurrentOrgName();
        return orgName != null ? orgName : "未知部门";
    }

    /**
     * 保存流式会话的 AI 回复
     */
    private void finishStreamSession(Long sessionId, String content,
                                     List<String> functionCallRecords, int totalTokens) {
        try {
            String functionCallsJson = functionCallRecords.isEmpty()
                    ? null
                    : "[" + joinStrings(functionCallRecords, ",") + "]";

            sessionService.addAssistantMessage(
                    sessionId, content, functionCallsJson, totalTokens,
                    properties.getLlm().getModel()
            );
        } catch (Exception e) {
            log.error("保存流式AI回复失败，sessionId={}", sessionId, e);
        }
    }

    /**
     * 安全发送 SSE done 事件
     */
    private void safeSendDone(SseEmitter emitter, String fullContent) {
        try {
            log.info("SSE 发送 done 事件: content={}bytes", fullContent != null ? fullContent.length() : 0);
            emitter.send(SseEmitter.event()
                    .name("done")
                    .data(objectMapper.writeValueAsString(fullContent)));
        } catch (IOException e) {
            log.warn("SSE 发送 done 事件失败: {}", e.getMessage());
        }
    }

    /**
     * 安全发送 SSE 状态事件
     */
    private void safeSendEvent(SseEmitter emitter, String eventName, String data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(objectMapper.writeValueAsString(data)));
        } catch (IOException e) {
            log.warn("SSE 发送 {} 事件失败: {}", eventName, e.getMessage());
        }
    }

    /**
     * 将函数结果格式化为 LLM 可理解的内容。
     * MiniMax M2.5 对 tool message 中的 JSON 会渲染为 [object Object]，
     * 所以直接返回纯文本，不包装为 JSON。同时将 ranking 类数据格式化为
     * 自然语言描述，避免模型内部推理时将其还原为结构化对象。
     */
    @SuppressWarnings("unchecked")
    private String formatFunctionResult(AiFunctionResult result) throws Exception {
        log.info("formatFunctionResult called, success={}, data={}", result.isSuccess(), result.getData());
        if (!result.isSuccess()) {
            return "执行失败: " + result.getError();
        }
        if (result.getData() == null) {
            return "执行成功（无返回数据）";
        }
        Map<String, Object> data = (Map<String, Object>) result.getData();
        // 如果包含 ranking 列表，格式化为自然语言排名
        if (data.containsKey("ranking") && data.get("ranking") instanceof List) {
            log.info("formatFunctionResult: using formatRankingData path");
            return formatRankingData(data);
        }
        StringBuilder sb = new StringBuilder();
        flattenToText(result.getData(), sb, 0);
        return sb.toString();
    }

    /**
     * 判断函数结果是否是排名类数据
     */
    @SuppressWarnings("unchecked")
    private boolean isRankingResult(AiFunctionResult result) {
        if (!result.isSuccess() || result.getData() == null) {
            return false;
        }
        Map<String, Object> data = (Map<String, Object>) result.getData();
        return data.containsKey("ranking") && data.get("ranking") instanceof List;
    }

    /**
     * 判断函数结果是否包含"嵌套的对象列表"。MiniMax-M2.5 对这种结构存在 [object Object] 输出 bug，
     * 需要绕过 follow-up LLM 调用直接返回预格式化文本。
     */
    @SuppressWarnings("unchecked")
    private boolean hasNestedListOfMaps(AiFunctionResult result) {
        if (!result.isSuccess() || result.getData() == null) {
            return false;
        }
        if (!(result.getData() instanceof Map)) {
            return false;
        }
        return mapContainsListOfMaps((Map<String, Object>) result.getData());
    }

    @SuppressWarnings("unchecked")
    private boolean mapContainsListOfMaps(Map<String, Object> map) {
        for (Object val : map.values()) {
            if (val instanceof List) {
                for (Object item : (List<Object>) val) {
                    if (item instanceof Map) {
                        return true;
                    }
                }
            } else if (val instanceof Map) {
                if (mapContainsListOfMaps((Map<String, Object>) val)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 将排名类数据格式化为自然语言描述，避免 MiniMax 推理时还原为对象
     */
    @SuppressWarnings("unchecked")
    private String formatRankingData(Map<String, Object> data) {
        log.info("formatRankingData called with data: {}", data);
        StringBuilder sb = new StringBuilder();
        Object periodObj = data.get("period");
        if (periodObj != null) {
            sb.append("查询月份: ").append(periodObj).append("\n");
        }
        List<Object> ranking = (List<Object>) data.get("ranking");
        if (ranking == null || ranking.isEmpty()) {
            sb.append("暂无排名数据。");
            return sb.toString();
        }
        sb.append("排名如下:\n");
        for (int i = 0; i < ranking.size(); i++) {
            if (!(ranking.get(i) instanceof Map)) continue;
            Map<String, Object> item = (Map<String, Object>) ranking.get(i);
            Object nameObj = item.get("merchantName");
            Object amountObj = item.get("totalAmount");
            Object qtyObj = item.get("totalQuantity");
            String name = (nameObj != null) ? nameObj.toString() : "未知商户";
            String amount = formatNumericValue(amountObj);
            String qty = formatNumericValue(qtyObj);
            sb.append("第").append(i + 1).append("名: ").append(name)
              .append(", 销售额 ").append(amount).append("元")
              .append(", 销售数量 ").append(qty).append("\n");
        }
        sb.append("共 ").append(ranking.size()).append(" 条记录。");
        return sb.toString();
    }

    /**
     * 格式化数值类型（处理 BigDecimal、Long、Integer 等）
     */
    private String formatNumericValue(Object obj) {
        if (obj == null) {
            return "0";
        }
        if (obj instanceof Number) {
            if (obj instanceof java.math.BigDecimal) {
                java.math.BigDecimal bd = (java.math.BigDecimal) obj;
                return bd.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
            }
            return obj.toString();
        }
        return obj.toString();
    }

    @SuppressWarnings("unchecked")
    private void flattenToText(Object obj, StringBuilder sb, int depth) {
        String indent = "";
        for (int i = 0; i < depth; i++) {
            indent += "  ";
        }
        if (obj == null) {
            return;
        } else if (obj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) obj;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                String key = entry.getKey();
                if (SKIP_FIELDS.contains(key)) continue;
                Object val = entry.getValue();
                if (val instanceof Map || val instanceof List) {
                    sb.append(indent).append(labelOf(key)).append(":\n");
                    flattenToText(val, sb, depth + 1);
                } else {
                    sb.append(indent).append(labelOf(key)).append(": ")
                      .append(formatValue(key, val)).append("\n");
                }
            }
        } else if (obj instanceof List) {
            // 使用 markdown bullet 而非 [N]，避免 MiniMax 将 [N] 视为 JS 数组语法再生成 [object Object]
            List<Object> list = (List<Object>) obj;
            int total = list.size();
            int showCount = Math.min(total, MAX_LIST_ITEMS_DISPLAY);
            for (int i = 0; i < showCount; i++) {
                Object item = list.get(i);
                if (item instanceof Map) {
                    sb.append(indent).append("- ");
                    Map<String, Object> itemMap = (Map<String, Object>) item;
                    boolean first = true;
                    for (Map.Entry<String, Object> e : itemMap.entrySet()) {
                        String k = e.getKey();
                        if (SKIP_FIELDS.contains(k)) continue;
                        Object v = e.getValue();
                        // 嵌套对象/列表跳过，避免单行过长；如需详见应按顶层字段展开
                        if (v instanceof Map || v instanceof List) continue;
                        if (!first) sb.append(", ");
                        first = false;
                        sb.append(labelOf(k)).append(": ").append(formatValue(k, v));
                    }
                    sb.append("\n");
                } else {
                    sb.append(indent).append("- ").append(item).append("\n");
                }
            }
            if (total > showCount) {
                sb.append(indent).append("（共 ").append(total).append(" 项，已显示前 ")
                  .append(showCount).append(" 项）\n");
            }
        } else {
            sb.append(indent).append(obj).append("\n");
        }
    }

    /**
     * 值格式化：比率字段转百分比，数字用 formatNumericValue 规整。
     */
    private String formatValue(String key, Object val) {
        if (val == null) {
            return "";
        }
        // 0-1 的比率字段展示为百分比
        if (val instanceof Number
                && (key.equals("rate") || key.equals("occupancyRate"))) {
            double d = ((Number) val).doubleValue();
            if (d >= 0 && d <= 1) {
                return String.format("%.2f%%", d * 100);
            }
        }
        if (val instanceof Number) {
            return formatNumericValue(val);
        }
        return val.toString();
    }

    /**
     * 拼接字符串列表（Java 8 兼容）
     */
    private String joinStrings(List<String> list, String delimiter) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(delimiter);
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }

    @PreDestroy
    public void destroy() {
        executorService.shutdownNow();
    }
}
