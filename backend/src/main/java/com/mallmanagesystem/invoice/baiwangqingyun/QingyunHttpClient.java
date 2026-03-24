package com.mallmanagesystem.invoice.baiwangqingyun;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.Map;

/**
 * 百望青云 HTTP 客户端
 * <p>
 * 特点：
 * 1. 请求体需要 SM4 加密
 * 2. 响应体的 data 字段需要 SM4 解密
 * 3. 请求头仅需 appKey（taxNo 可选）
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-17
 */
@Slf4j
@Component
public class QingyunHttpClient {

    @Value("${baiwang-qingyun.base-url:}")
    private String baseUrl;

    @Value("${baiwang-qingyun.app-key:}")
    private String appKey;

    @Value("${baiwang-qingyun.app-secret:}")
    private String appSecret;

    @Value("${baiwang-qingyun.default-tax-no:}")
    private String defaultTaxNo;

    @Value("${baiwang-qingyun.timeout:30000}")
    private int timeout;

    @Value("${baiwang-qingyun.retry-times:3}")
    private int retryTimes;

    @Value("${baiwang-qingyun.retry-interval:1000}")
    private long retryInterval;

    /**
     * SM4 密钥（缓存）
     */
    private String sm4Key;

    @PostConstruct
    public void init() {
        if (StrUtil.isNotBlank(appSecret)) {
            this.sm4Key = QingyunSM4Util.generateKey(appSecret);
            log.info("百望青云客户端初始化完成 - baseUrl: {}, appKey: {}, 密钥已生成", baseUrl, appKey);
        } else {
            log.warn("百望青云客户端未配置 appSecret，SM4 加密将不可用");
        }
    }

    /**
     * 发送 POST 请求（自动加解密）
     *
     * @param apiPath     API 路径
     * @param request     请求对象（明文）
     * @param responseType 响应类型
     * @return 解密后的响应对象
     */
    public <T> T post(String apiPath, Object request, Class<T> responseType) {
        return post(apiPath, request, responseType, null);
    }

    /**
     * 发送 POST 请求（自动加解密，可指定税号）
     *
     * @param apiPath     API 路径
     * @param request     请求对象（明文）
     * @param responseType 响应类型
     * @param taxNo       销方税号（可选，为空则使用默认税号）
     * @return 解密后的响应对象
     */
    public <T> T post(String apiPath, Object request, Class<T> responseType, String taxNo) {
        if (StrUtil.isBlank(sm4Key)) {
            throw new QingyunApiException("SM4 密钥未初始化，请检查 appSecret 配置");
        }

        String url = baseUrl + apiPath;
        Exception lastException = null;

        for (int attempt = 1; attempt <= retryTimes; attempt++) {
            try {
                // 1. 序列化请求对象
                String jsonBody = JSON.toJSONString(request);
                log.debug("请求明文 - API: {}, Body: {}", apiPath, jsonBody);

                // 2. SM4 加密
                String encryptedData = QingyunSM4Util.encrypt(sm4Key, jsonBody);

                // 3. 构建请求体
                Map<String, String> requestBody = new HashMap<>();
                requestBody.put("data", encryptedData);
                String requestJson = JSON.toJSONString(requestBody);

                // 4. 构建请求头
                String effectiveTaxNo = StrUtil.isNotBlank(taxNo) ? taxNo : defaultTaxNo;

                log.info("发送请求 - URL: {}, 尝试: {}/{}, appKey: {}, taxNo: {}", url, attempt, retryTimes, appKey, effectiveTaxNo);
                log.info("请求明文 - {}", JSON.toJSONString(request));

                HttpRequest httpRequest = HttpRequest.post(url)
                        .timeout(timeout)
                        .header("Content-Type", "application/json")
                        .header("appKey", appKey);

                // 注意：根据演示环境说明，Header中不要勾选taxNo，taxNo通过请求体传入
                // 移除此处的 taxNo header

                httpRequest.body(requestJson);

                // 5. 发送请求
                HttpResponse response = httpRequest.execute();

                // 6. 检查 HTTP 状态
                if (!response.isOk()) {
                    String errorBody = response.body();
                    log.error("HTTP 错误 - 状态码: {}, 响应: {}", response.getStatus(), errorBody);
                    throw new QingyunApiException("HTTP 请求失败，状态码: " + response.getStatus());
                }

                // 7. 解析响应
                String responseBody = response.body();
                log.debug("响应体 - {}", responseBody);

                JSONObject respJson = JSON.parseObject(responseBody);

                // 检查业务状态
                Boolean success = respJson.getBoolean("success");
                String code = respJson.getString("code");
                String message = respJson.getString("message");

                if (success == null || !success) {
                    log.error("业务错误 - code: {}, message: {}", code, message);
                    throw new QingyunApiException(code, message);
                }

                // 8. 解密响应数据
                String encryptedRespData = respJson.getString("data");
                if (StrUtil.isBlank(encryptedRespData)) {
                    log.warn("响应 data 为空");
                    return null;
                }

                String decryptedData = QingyunSM4Util.decrypt(sm4Key, encryptedRespData);
                log.debug("响应明文 - {}", decryptedData);

                return JSON.parseObject(decryptedData, responseType);

            } catch (QingyunApiException e) {
                // 业务异常直接抛出，不重试
                throw e;
            } catch (Exception e) {
                lastException = e;
                log.error("请求异常 - URL: {}, 尝试: {}/{}, 错误: {}", url, attempt, retryTimes, e.getMessage());

                if (attempt < retryTimes) {
                    try {
                        Thread.sleep(retryInterval);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new QingyunApiException("REQUEST_INTERRUPTED", "请求被中断", ie);
                    }
                }
            }
        }

        throw new QingyunApiException("REQUEST_FAILED", "请求失败，已重试 " + retryTimes + " 次: " + (lastException != null ? lastException.getMessage() : ""), lastException);
    }

    /**
     * 发送 GET 请求（用于查询接口，某些接口可能用 POST）
     *
     * @param apiPath     API 路径
     * @param params      查询参数
     * @param responseType 响应类型
     * @return 解密后的响应对象
     */
    public <T> T get(String apiPath, Map<String, Object> params, Class<T> responseType) {
        return get(apiPath, params, responseType, null);
    }

    /**
     * 发送 GET 请求（可指定税号）
     */
    public <T> T get(String apiPath, Map<String, Object> params, Class<T> responseType, String taxNo) {
        if (StrUtil.isBlank(sm4Key)) {
            throw new QingyunApiException("SM4 密钥未初始化，请检查 appSecret 配置");
        }

        String url = baseUrl + apiPath;

        try {
            // 构建查询字符串并加密
            String queryString = buildQueryString(params);
            String encryptedData = QingyunSM4Util.encrypt(sm4Key, queryString);

            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("data", encryptedData);

            String effectiveTaxNo = StrUtil.isNotBlank(taxNo) ? taxNo : defaultTaxNo;

            HttpRequest httpRequest = HttpRequest.get(url)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("appKey", appKey);

            // 注意：根据演示环境说明，Header中不要勾选taxNo

            httpRequest.body(JSON.toJSONString(requestBody));

            HttpResponse response = httpRequest.execute();

            if (!response.isOk()) {
                throw new QingyunApiException("HTTP 请求失败，状态码: " + response.getStatus());
            }

            JSONObject respJson = JSON.parseObject(response.body());
            Boolean success = respJson.getBoolean("success");

            if (success == null || !success) {
                throw new QingyunApiException(respJson.getString("code"), respJson.getString("message"));
            }

            String encryptedRespData = respJson.getString("data");
            if (StrUtil.isBlank(encryptedRespData)) {
                return null;
            }

            String decryptedData = QingyunSM4Util.decrypt(sm4Key, encryptedRespData);
            return JSON.parseObject(decryptedData, responseType);

        } catch (QingyunApiException e) {
            throw e;
        } catch (Exception e) {
            throw new QingyunApiException("GET_REQUEST_FAILED", "GET 请求失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建查询字符串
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
            sb.append(entry.getKey()).append("=").append(entry.getValue() != null ? entry.getValue().toString() : "");
        }
        return sb.toString();
    }

    /**
     * 检查客户端是否已配置
     */
    public boolean isConfigured() {
        return StrUtil.isNotBlank(baseUrl) && StrUtil.isNotBlank(appKey) && StrUtil.isNotBlank(appSecret);
    }

    /**
     * 获取默认税号
     */
    public String getDefaultTaxNo() {
        return defaultTaxNo;
    }

    /**
     * 发送 POST 请求，返回解密后的原始字符串（用于处理数组响应）
     *
     * @param apiPath API 路径
     * @param request 请求对象（明文）
     * @return 解密后的响应字符串
     */
    public String postRaw(String apiPath, Object request) {
        return postRaw(apiPath, request, null);
    }

    /**
     * 发送 POST 请求，返回解密后的原始字符串（用于处理数组响应，可指定税号）
     */
    public String postRaw(String apiPath, Object request, String taxNo) {
        if (StrUtil.isBlank(sm4Key)) {
            throw new QingyunApiException("SM4 密钥未初始化，请检查 appSecret 配置");
        }

        String url = baseUrl + apiPath;

        try {
            // 1. 序列化请求对象
            String jsonBody = JSON.toJSONString(request);
            log.debug("请求明文 - API: {}, Body: {}", apiPath, jsonBody);

            // 2. SM4 加密
            String encryptedData = QingyunSM4Util.encrypt(sm4Key, jsonBody);

            // 3. 构建请求体
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("data", encryptedData);
            String requestJson = JSON.toJSONString(requestBody);

            // 4. 构建请求头
            String effectiveTaxNo = StrUtil.isNotBlank(taxNo) ? taxNo : defaultTaxNo;

            log.info("发送请求 - URL: {}, appKey: {}, taxNo: {}", url, appKey, effectiveTaxNo);

            HttpRequest httpRequest = HttpRequest.post(url)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("appKey", appKey);

            httpRequest.body(requestJson);

            // 5. 发送请求
            HttpResponse response = httpRequest.execute();

            // 6. 检查 HTTP 状态
            if (!response.isOk()) {
                String errorBody = response.body();
                log.error("HTTP 错误 - 状态码: {}, 响应: {}", response.getStatus(), errorBody);
                throw new QingyunApiException("HTTP 请求失败，状态码: " + response.getStatus());
            }

            // 7. 解析响应
            String responseBody = response.body();
            log.debug("响应体 - {}", responseBody);

            JSONObject respJson = JSON.parseObject(responseBody);

            // 检查业务状态
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");

            if (success == null || !success) {
                log.error("业务错误 - code: {}, message: {}", code, message);
                throw new QingyunApiException(code, message);
            }

            // 8. 解密响应数据
            String encryptedRespData = respJson.getString("data");
            if (StrUtil.isBlank(encryptedRespData)) {
                log.warn("响应 data 为空");
                return null;
            }

            String decryptedData = QingyunSM4Util.decrypt(sm4Key, encryptedRespData);
            log.debug("响应明文 - {}", decryptedData);

            return decryptedData;

        } catch (QingyunApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("请求异常 - URL: {}, 错误: {}", url, e.getMessage(), e);
            throw new QingyunApiException("REQUEST_FAILED", "请求失败: " + e.getMessage(), e);
        }
    }
}
