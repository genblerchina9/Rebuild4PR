package com.mallmanagesystem.invoice.nuonuo;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import nuonuo.open.sdk.NNOpenSDK;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 诺诺 HTTP 客户端（基于官方SDK）
 * <p>
 * 使用诺诺官方 NNOpenSDK，签名由SDK内部自动处理。
 * </p>
 *
 * @author system
 * @version 2.0.0
 * @since 2026-03-17
 */
@Slf4j
@Component
public class NuonuoHttpClient {

    @Value("${nuonuo.invoice.base-url:https://sdk.nuonuo.com/open/v1/services}")
    private String baseUrl;

    @Value("${nuonuo.invoice.app-key:}")
    private String appKey;

    @Value("${nuonuo.invoice.app-secret:}")
    private String appSecret;

    @Value("${nuonuo.invoice.access-token:}")
    private String accessToken;

    @Value("${nuonuo.invoice.default-tax-num:}")
    private String defaultTaxNum;

    @Value("${nuonuo.invoice.timeout:30000}")
    private int timeout;

    /**
     * 调用诺诺接口（使用官方SDK）
     *
     * @param method      接口方法名，如 nuonuo.OpeMplatform.requestBillingNew
     * @param privateBody 接口私有参数（业务数据）
     * @return 诺诺响应中的 result 字段（JSONObject），失败时抛出运行时异常
     */
    public JSONObject call(String method, JSONObject privateBody) {
        return call(method, privateBody, true);
    }

    /**
     * 调用诺诺接口（使用官方SDK）
     *
     * @param method        接口方法名
     * @param privateBody   接口私有参数（业务数据）
     * @param wrapWithOrder 是否包装为 order 字段（开票接口需要，查询接口不需要）
     * @return 诺诺响应中的 result 字段（JSONObject），失败时抛出运行时异常
     */
    public JSONObject call(String method, JSONObject privateBody, boolean wrapWithOrder) {
        // 使用官方SDK实例
        NNOpenSDK sdk = NNOpenSDK.getIntance();

        // 生成 senid（32位随机字符串）
        String senid = UUID.randomUUID().toString().replace("-", "");

        // 根据接口类型决定是否包装为 order 字段
        String content;
        if (wrapWithOrder) {
            JSONObject body = new JSONObject();
            body.put("order", privateBody);
            content = body.toJSONString();
        } else {
            content = privateBody.toJSONString();
        }

        // ============== 完整请求报文（用于技术排查）==============
        log.info("\n" +
                "╔══════════════════════════════════════════════════════════════╗\n" +
                "║        诺诺 API 请求（官方SDK）- 技术排查用                    ║\n" +
                "╠══════════════════════════════════════════════════════════════╣\n" +
                "║ POST {}\n" +
                "║ method      : {}\n" +
                "║ senid       : {}\n" +
                "║ appKey      : {}\n" +
                "║ accessToken : {}...\n" +
                "║ userTax     : {}\n" +
                "╠════════════════════ Request Body ════════════════════════════╣\n" +
                "{}\n" +
                "╚══════════════════════════════════════════════════════════════╝",
                baseUrl, method, senid, appKey,
                accessToken != null && accessToken.length() > 10 ? accessToken.substring(0, 10) + "***" : "N/A",
                defaultTaxNum,
                content);

        try {
            // 调用官方SDK（签名由SDK内部自动处理）
            String resultStr = sdk.sendPostSyncRequest(
                    baseUrl,
                    senid,
                    appKey,
                    appSecret,
                    accessToken,
                    defaultTaxNum,
                    method,
                    content
            );

            log.info("\n" +
                    "╔══════════════════════════════════════════════════════════════╗\n" +
                    "║              诺诺 API 响应（官方SDK）                          ║\n" +
                    "╠══════════════════════════════════════════════════════════════╣\n" +
                    "║ method: {}\n" +
                    "╠════════════════════ Response Body ════════════════════════════╣\n" +
                    "{}\n" +
                    "╚══════════════════════════════════════════════════════════════╝",
                    method, resultStr);

            JSONObject resp = JSON.parseObject(resultStr);
            String code = resp.getString("code");
            String describe = resp.getString("describe");

            // 打印完整响应的 hex（避免乱码截断）
            if ("nuonuo.OpeMplatform.saveInvoiceRedConfirm".equals(method)) {
                byte[] respBytes = resultStr.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                StringBuilder respHex = new StringBuilder();
                for (byte b : respBytes) respHex.append(String.format("%02X", b));
                log.info("saveInvoiceRedConfirm 完整响应 hex={}", respHex.toString());
            }

            if (!"E0000".equals(code)) {
                // 打印 describe 的 hex，避免日志乱码
                byte[] descBytes = describe != null ? describe.getBytes(java.nio.charset.StandardCharsets.UTF_8) : new byte[0];
                StringBuilder hex = new StringBuilder();
                for (byte b : descBytes) hex.append(String.format("%02X", b));
                log.warn("诺诺接口调用失败 method={}, code={}, describe_hex={}", method, code, hex.toString());
                throw new NuonuoApiException(code, describe);
            }

            Object resultRaw = resp.get("result");
            log.info("诺诺响应 result 类型={}, 值={}", resultRaw == null ? "null" : resultRaw.getClass().getSimpleName(), resultRaw);
            JSONObject result;
            if (resultRaw instanceof JSONObject) {
                result = (JSONObject) resultRaw;
            } else if (resultRaw instanceof String) {
                // result 是字符串时尝试解析为 JSON，否则包装成 {"value": "..."}
                String resultStr2 = (String) resultRaw;
                try {
                    result = JSON.parseObject(resultStr2);
                } catch (Exception ex) {
                    result = new JSONObject();
                    result.put("value", resultStr2);
                }
            } else {
                result = new JSONObject();
            }
            return result;

        } catch (NuonuoApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("诺诺接口请求异常 method={}", method, e);
            throw new RuntimeException("诺诺接口请求失败: " + e.getMessage(), e);
        }
    }

    /**
     * 调用诺诺接口，result 字段为数组时使用（如 queryInvoiceResult）
     */
    public JSONArray callForArray(String method, JSONObject privateBody, boolean wrapWithOrder) {
        NNOpenSDK sdk = NNOpenSDK.getIntance();
        String senid = UUID.randomUUID().toString().replace("-", "");
        String content = wrapWithOrder
                ? new JSONObject() {{ put("order", privateBody); }}.toJSONString()
                : privateBody.toJSONString();

        try {
            String resultStr = sdk.sendPostSyncRequest(
                    baseUrl, senid, appKey, appSecret, accessToken, defaultTaxNum, method, content);

            log.info("诺诺响应 method={} body={}", method, resultStr);

            JSONObject resp = JSON.parseObject(resultStr);
            String code = resp.getString("code");
            if (!"E0000".equals(code)) {
                throw new NuonuoApiException(code, resp.getString("describe"));
            }

            // result 可能是数组或对象，统一转为数组
            Object result = resp.get("result");
            if (result instanceof JSONArray) {
                return (JSONArray) result;
            } else if (result instanceof JSONObject) {
                JSONArray arr = new JSONArray();
                arr.add(result);
                return arr;
            }
            return new JSONArray();

        } catch (NuonuoApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("诺诺接口请求异常 method={}", method, e);
            throw new RuntimeException("诺诺接口请求失败: " + e.getMessage(), e);
        }
    }
}
