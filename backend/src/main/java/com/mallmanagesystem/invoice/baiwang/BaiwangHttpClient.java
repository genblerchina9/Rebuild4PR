package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 百旺HTTP客户端
 * <p>
 * 提供与百旺数电票API的HTTP通信功能，包含签名验证和重试机制
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Component
public class BaiwangHttpClient {

    @Value("${baiwang.base-url}")
    private String baseUrl;

    @Value("${baiwang.app-secret}")
    private String appSecret;

    @Value("${baiwang.key}")
    private String key;

    @Value("${baiwang.timeout:30000}")
    private int timeout;

    @Value("${baiwang.retry-times:3}")
    private int retryTimes;

    @Value("${baiwang.retry-interval:10000}")
    private long retryInterval;

    /**
     * POST请求
     *
     * @param apiPath API路径（不包含baseUrl）
     * @param requestBody 请求体JSON字符串
     * @return HTTP响应
     * @throws RuntimeException 当所有重试都失败时抛出
     */
    public HttpResponse post(String apiPath, String requestBody) {
        return executeWithRetry(() -> {
            String url = baseUrl + apiPath;
            String timestamp = BaiwangSignUtil.getTimestamp();
            String nonce = BaiwangSignUtil.generateNonce();
            String signature = BaiwangSignUtil.sign(appSecret, nonce, timestamp, requestBody, key);

            log.debug("POST请求 - URL: {}, Timestamp: {}, Nonce: {}, Signature: {}", url, timestamp, nonce, signature);

            return HttpRequest.post(url)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("X-Timestamp", timestamp)
                    .header("X-Nonce", nonce)
                    .header("X-Signature", signature)
                    .body(requestBody)
                    .execute();
        }, "POST", apiPath);
    }

    /**
     * GET请求
     *
     * @param apiPath API路径（不包含baseUrl）
     * @param params 请求参数
     * @return HTTP响应
     * @throws RuntimeException 当所有重试都失败时抛出
     */
    public HttpResponse get(String apiPath, Map<String, Object> params) {
        return executeWithRetry(() -> {
            String url = baseUrl + apiPath;
            String timestamp = BaiwangSignUtil.getTimestamp();
            String nonce = BaiwangSignUtil.generateNonce();
            String queryString = buildQueryString(params);
            String requestBody = queryString.isEmpty() ? "" : queryString;
            String signature = BaiwangSignUtil.sign(appSecret, nonce, timestamp, requestBody, key);

            log.debug("GET请求 - URL: {}, Query: {}, Timestamp: {}, Nonce: {}, Signature: {}", url, queryString, timestamp, nonce, signature);

            HttpRequest request = HttpRequest.get(url)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("X-Timestamp", timestamp)
                    .header("X-Nonce", nonce)
                    .header("X-Signature", signature);

            // 如果有查询参数，添加到URL中
            if (!queryString.isEmpty()) {
                request.form(queryString);
            }

            return request.execute();
        }, "GET", apiPath);
    }

    /**
     * 构建查询字符串
     *
     * @param params 参数Map
     * @return 查询字符串（格式：key1=value1&key2=value2）
     */
    private String buildQueryString(Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            if (sb.length() > 0) {
                sb.append("&");
            }
            sb.append(entry.getKey())
                    .append("=")
                    .append(entry.getValue() != null ? entry.getValue().toString() : "");
        }
        return sb.toString();
    }

    /**
     * 带重试机制的执行方法
     *
     * @param operation 操作接口
     * @param method HTTP方法（用于日志）
     * @param apiPath API路径（用于日志）
     * @return HTTP响应
     * @throws RuntimeException 当所有重试都失败时抛出
     */
    private HttpResponse executeWithRetry(RunnableWithReturn<HttpResponse> operation, String method, String apiPath) {
        Exception lastException = null;

        for (int attempt = 1; attempt <= retryTimes; attempt++) {
            try {
                log.info("开始执行{}请求 - API: {}, 尝试次数: {}/{}", method, apiPath, attempt, retryTimes);
                HttpResponse response = operation.run();

                // 检查响应状态码
                if (response.isOk()) {
                    log.info("{}请求成功 - API: {}, 状态码: {}, 响应长度: {}", method, apiPath, response.getStatus(), response.bodyBytes().length);
                    return response;
                } else {
                    String errorBody = response.body();
                    log.warn("{}请求失败 - API: {}, 状态码: {}, 响应体: {}", method, apiPath, response.getStatus(), errorBody);

                    // 如果是客户端错误（4xx），不进行重试
                    if (response.getStatus() >= 400 && response.getStatus() < 500) {
                        throw new RuntimeException("客户端错误，状态码: " + response.getStatus() + ", 响应: " + errorBody);
                    }
                }
            } catch (Exception e) {
                lastException = e;
                log.error("执行{}请求时发生异常 - API: {}, 尝试次数: {}/{}", method, apiPath, attempt, retryTimes, e);

                // 如果是最后一次尝试，直接抛出异常
                if (attempt == retryTimes) {
                    throw new RuntimeException("所有重试均失败 - API: " + apiPath + ", 最后错误: " + e.getMessage(), e);
                }

                // 等待重试间隔
                try {
                    Thread.sleep(retryInterval);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("重试等待被中断 - API: " + apiPath, ie);
                }
            }
        }

        // 理论上不会执行到这里，但为了完整性
        throw new RuntimeException("执行" + method + "请求失败 - API: " + apiPath, lastException);
    }

    /**
     * 功能接口，用于支持方法引用
     *
     * @param <T> 返回类型
     */
    @FunctionalInterface
    private interface RunnableWithReturn<T> {
        T run();
    }

    /**
     * 发送POST请求并返回JSON对象
     *
     * @param apiPath API路径
     * @param requestBody 请求体
     * @param responseType 响应类型
     * @return 响应对象
     */
    public <T> T postForObject(String apiPath, String requestBody, Class<T> responseType) {
        HttpResponse response = post(apiPath, requestBody);
        String responseBody = response.body();
        log.debug("响应体: {}", responseBody);
        return JSON.parseObject(responseBody, responseType);
    }

    /**
     * 发送GET请求并返回JSON对象
     *
     * @param apiPath API路径
     * @param params 请求参数
     * @param responseType 响应类型
     * @return 响应对象
     */
    public <T> T getForObject(String apiPath, Map<String, Object> params, Class<T> responseType) {
        HttpResponse response = get(apiPath, params);
        String responseBody = response.body();
        log.debug("响应体: {}", responseBody);
        return JSON.parseObject(responseBody, responseType);
    }
}