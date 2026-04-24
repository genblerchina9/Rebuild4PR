package com.mallmanagesystem.ai.llm;

import com.mallmanagesystem.ai.dto.LlmRequest;
import com.mallmanagesystem.ai.dto.LlmResponse;

/**
 * LLM客户端接口
 * 封装与大语言模型的HTTP通信，支持同步和流式两种调用方式。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
public interface LlmClient {

    /**
     * 同步对话调用
     *
     * @param request LLM请求参数
     * @return LLM响应结果
     */
    LlmResponse chat(LlmRequest request);

    /**
     * SSE流式对话调用
     *
     * @param request  LLM请求参数（stream 字段会被强制设为 true）
     * @param callback 流式事件回调
     */
    void chatStream(LlmRequest request, StreamCallback callback);

    /**
     * 流式回调接口
     */
    interface StreamCallback {

        /**
         * 收到一个文本token
         *
         * @param token 文本片段
         */
        void onToken(String token);

        /**
         * 收到函数调用片段
         *
         * @param name      函数名
         * @param arguments 参数JSON片段
         */
        void onFunctionCall(String name, String arguments);

        /**
         * 流式传输完成
         *
         * @param response 聚合后的完整响应
         */
        void onComplete(LlmResponse response);

        /**
         * 发生错误
         *
         * @param e 异常信息
         */
        void onError(Exception e);
    }
}
