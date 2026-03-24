package com.mallmanagesystem.invoice.baiwangqingyun;

import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SmUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.SM4;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 百望青云接口集成测试
 * 直接运行 main 方法测试接口
 */
public class QingyunApiIntegrationTest {

    private static final String APP_SECRET = "113cf43d-2b79-43ab-99d8-ebe9387b526e";
    private static final String BASE_URL = "http://qingyun.baiwang.com";
    private static final String APP_KEY = "1003984";
    private static final String TAX_NO = "9933666666666666QY";

    public static void main(String[] args) {
        System.out.println("=== 百望青云接口集成测试 ===\n");

        // 生成 SM4 密钥
        String sm4Key = generateKey(APP_SECRET);
        System.out.println("SM4密钥: " + sm4Key);
        System.out.println("期望密钥: 61376133373030346430346236383364");
        System.out.println("密钥匹配: " + "61376133373030346430346236383364".equals(sm4Key));
        System.out.println();

        // 测试1: 官方最简示例（100%匹配文档中的开票报文样例）
        testOfficialMinimalExample(sm4Key);

        // 测试2: 官方示例 + orderDateTime（完整字段版）
        testOfficialWithDateTime(sm4Key);

        // 测试3: 带销方完整信息的请求
        testFullSellerInfo(sm4Key);

        // 测试4: 添加 sellerName 和 invoiceTerminalCode
        testWithTerminalCode(sm4Key);

        // 测试5: 13%税率场景
        testWithTaxRate(sm4Key);

        System.out.println("\n=== 测试完成 ===");
    }

    /**
     * 测试5: 13%税率场景（模拟实际业务数据）
     * 验证含税率 > 0 时的请求格式
     */
    private static void testWithTaxRate(String sm4Key) {
        System.out.println("\n--- 测试5: 13%%税率场景 ---");

        String orderNo = "TAX13" + System.currentTimeMillis();

        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", orderNo);
        request.put("orderDateTime", "2026-03-24 12:00:00");
        request.put("taxNo", TAX_NO);
        request.put("buyerName", "测试购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "0");
        request.put("drawer", "开票员");
        request.put("checker", "复核员");
        request.put("payee", "收款员");
        request.put("sellerBankName", "测试银行");
        request.put("sellerBankNumber", "");
        request.put("sellerAddress", "测试地址");
        request.put("sellerPhone", "0571-88888888");

        // 模拟实际业务数据：含税单价=200，税率=13%
        // goodsPrice = 200/1.13 = 176.99（不含税单价）
        // 后端会自动计算：176.99 × 1.13 = 199.99 ≈ 200
        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "测试商品");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsCode", "1070223020000000000");
        detail.put("goodsQuantity", "1");
        detail.put("goodsPrice", "176.99");  // 不含税单价
        detail.put("goodsTaxRate", "0.13");  // 13%税率
        detail.put("goodsUnit", "个");

        request.put("invoiceDetailList", new Object[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("请求明文: " + jsonBody);

        String encrypted = encrypt(sm4Key, jsonBody);
        Map<String, String> body = new HashMap<>();
        body.put("data", encrypted);

        try {
            HttpResponse response = HttpRequest.post(BASE_URL + "/qing-yun/invoice/issue")
                    .header("Content-Type", "application/json")
                    .header("appKey", APP_KEY)
                    .body(JSON.toJSONString(body))
                    .timeout(30000)
                    .execute();

            System.out.println("HTTP状态: " + response.getStatus());
            String respBody = response.body();
            System.out.println("响应体: " + respBody);

            JSONObject respJson = JSON.parseObject(respBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");
            System.out.println("success: " + success + ", code: " + code + ", message: " + message);

            if (success != null && success) {
                String data = respJson.getString("data");
                if (StrUtil.isNotBlank(data)) {
                    String decrypted = decrypt(sm4Key, data);
                    System.out.println("解密后: " + decrypted);
                }
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String generateKey(String appSecret) {
        String md5 = DigestUtil.md5Hex(appSecret).toLowerCase();
        String keyStr = md5.substring(0, 16);
        return HexUtil.encodeHexStr(keyStr.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 测试1: 官方最简示例（100%匹配文档3.3节"开票报文样例"）
     * 这是文档中明确说明可以用来测试的请求
     */
    private static void testOfficialMinimalExample(String sm4Key) {
        System.out.println("--- 测试1: 官方最简示例（文档3.3节开票报文样例）---");

        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", "11111113334");
        request.put("orderDateTime", "2024-10-31 16:29:07");
        request.put("taxNo", TAX_NO);
        request.put("buyerName", "购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "0");

        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "自行车");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsQuantity", "10");
        detail.put("goodsPrice", "1");
        detail.put("goodsTaxRate", "0");

        request.put("invoiceDetailList", new Object[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("请求明文: " + jsonBody);

        String encrypted = encrypt(sm4Key, jsonBody);
        Map<String, String> body = new HashMap<>();
        body.put("data", encrypted);

        try {
            HttpResponse response = HttpRequest.post(BASE_URL + "/qing-yun/invoice/issue")
                    .header("Content-Type", "application/json")
                    .header("appKey", APP_KEY)
                    .body(JSON.toJSONString(body))
                    .timeout(30000)
                    .execute();

            System.out.println("HTTP状态: " + response.getStatus());
            String respBody = response.body();
            System.out.println("响应体: " + respBody);

            JSONObject respJson = JSON.parseObject(respBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");
            System.out.println("success: " + success + ", code: " + code + ", message: " + message);

            if (success != null && success) {
                String data = respJson.getString("data");
                if (StrUtil.isNotBlank(data)) {
                    String decrypted = decrypt(sm4Key, data);
                    System.out.println("解密后: " + decrypted);
                }
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 测试2: 官方示例 + orderDateTime（动态生成）
     */
    private static void testOfficialWithDateTime(String sm4Key) {
        System.out.println("\n--- 测试2: 官方示例 + 动态orderDateTime ---");

        String orderNo = "TEST" + System.currentTimeMillis();
        String orderDateTime = "2026-03-24 12:00:00";

        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", orderNo);
        request.put("orderDateTime", orderDateTime);
        request.put("taxNo", TAX_NO);
        request.put("buyerName", "购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "0");

        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "自行车");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsQuantity", "10");
        detail.put("goodsPrice", "1");
        detail.put("goodsTaxRate", "0");

        request.put("invoiceDetailList", new Object[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("请求明文: " + jsonBody);

        String encrypted = encrypt(sm4Key, jsonBody);
        Map<String, String> body = new HashMap<>();
        body.put("data", encrypted);

        try {
            HttpResponse response = HttpRequest.post(BASE_URL + "/qing-yun/invoice/issue")
                    .header("Content-Type", "application/json")
                    .header("appKey", APP_KEY)
                    .body(JSON.toJSONString(body))
                    .timeout(30000)
                    .execute();

            System.out.println("HTTP状态: " + response.getStatus());
            String respBody = response.body();
            System.out.println("响应体: " + respBody);

            JSONObject respJson = JSON.parseObject(respBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");
            System.out.println("success: " + success + ", code: " + code + ", message: " + message);

            if (success != null && success) {
                String data = respJson.getString("data");
                if (StrUtil.isNotBlank(data)) {
                    String decrypted = decrypt(sm4Key, data);
                    System.out.println("解密后: " + decrypted);
                }
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 测试3: 带销方完整信息的请求
     */
    private static void testFullSellerInfo(String sm4Key) {
        System.out.println("\n--- 测试3: 带销方完整信息 ---");

        String orderNo = "TEST" + System.currentTimeMillis();

        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", orderNo);
        request.put("orderDateTime", "2026-03-24 12:00:00");
        request.put("taxNo", TAX_NO);
        request.put("buyerName", "购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "0");
        request.put("drawer", "开票员");
        request.put("checker", "复核员");
        request.put("payee", "收款员");
        request.put("sellerBankName", "测试银行");
        request.put("sellerBankNumber", "");
        request.put("sellerAddress", "测试地址");
        request.put("sellerPhone", "0571-88888888");

        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "自行车");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsQuantity", "10");
        detail.put("goodsPrice", "1");
        detail.put("goodsTaxRate", "0");

        request.put("invoiceDetailList", new Object[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("请求明文: " + jsonBody);

        String encrypted = encrypt(sm4Key, jsonBody);
        Map<String, String> body = new HashMap<>();
        body.put("data", encrypted);

        try {
            HttpResponse response = HttpRequest.post(BASE_URL + "/qing-yun/invoice/issue")
                    .header("Content-Type", "application/json")
                    .header("appKey", APP_KEY)
                    .body(JSON.toJSONString(body))
                    .timeout(30000)
                    .execute();

            System.out.println("HTTP状态: " + response.getStatus());
            String respBody = response.body();
            System.out.println("响应体: " + respBody);

            JSONObject respJson = JSON.parseObject(respBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");
            System.out.println("success: " + success + ", code: " + code + ", message: " + message);

            if (success != null && success) {
                String data = respJson.getString("data");
                if (StrUtil.isNotBlank(data)) {
                    String decrypted = decrypt(sm4Key, data);
                    System.out.println("解密后: " + decrypted);
                }
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 测试4: 添加 sellerName 和 invoiceTerminalCode
     * 演示环境可能需要这些字段
     */
    private static void testWithTerminalCode(String sm4Key) {
        System.out.println("\n--- 测试4: 添加 sellerName 和 invoiceTerminalCode ---");

        String orderNo = "TEST" + System.currentTimeMillis();

        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", orderNo);
        request.put("orderDateTime", "2026-03-24 12:00:00");
        request.put("taxNo", TAX_NO);
        request.put("buyerName", "购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "0");
        request.put("sellerName", "测试企业");
        request.put("invoiceTerminalCode", "9933666666666666QY");
        request.put("drawer", "开票员");
        request.put("checker", "复核员");
        request.put("payee", "收款员");
        request.put("sellerBankName", "测试银行");
        request.put("sellerBankNumber", "");
        request.put("sellerAddress", "测试地址");
        request.put("sellerPhone", "0571-88888888");

        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "自行车");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsQuantity", "10");
        detail.put("goodsPrice", "1");
        detail.put("goodsTaxRate", "0");

        request.put("invoiceDetailList", new Object[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("请求明文: " + jsonBody);

        String encrypted = encrypt(sm4Key, jsonBody);
        Map<String, String> body = new HashMap<>();
        body.put("data", encrypted);

        try {
            HttpResponse response = HttpRequest.post(BASE_URL + "/qing-yun/invoice/issue")
                    .header("Content-Type", "application/json")
                    .header("appKey", APP_KEY)
                    .body(JSON.toJSONString(body))
                    .timeout(30000)
                    .execute();

            System.out.println("HTTP状态: " + response.getStatus());
            String respBody = response.body();
            System.out.println("响应体: " + respBody);

            JSONObject respJson = JSON.parseObject(respBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");
            System.out.println("success: " + success + ", code: " + code + ", message: " + message);

            if (success != null && success) {
                String data = respJson.getString("data");
                if (StrUtil.isNotBlank(data)) {
                    String decrypted = decrypt(sm4Key, data);
                    System.out.println("解密后: " + decrypted);
                }
            }
        } catch (Exception e) {
            System.out.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String encrypt(String hexKey, String data) {
        byte[] keyBytes = HexUtil.decodeHex(hexKey);
        SM4 sm4 = SmUtil.sm4(keyBytes);
        return sm4.encryptHex(data, StandardCharsets.UTF_8);
    }

    private static String decrypt(String hexKey, String encryptedData) {
        byte[] keyBytes = HexUtil.decodeHex(hexKey);
        SM4 sm4 = SmUtil.sm4(keyBytes);
        return sm4.decryptStr(encryptedData, StandardCharsets.UTF_8);
    }
}
