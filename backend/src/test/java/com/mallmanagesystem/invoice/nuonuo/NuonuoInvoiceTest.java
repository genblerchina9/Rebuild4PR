package com.mallmanagesystem.invoice.nuonuo;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * 诺诺开票接口测试类
 * <p>
 * 使用官方SDK调用方式 + 当前项目配置参数
 * 用于排查是参数问题还是报文格式问题
 * </p>
 *
 * 运行方式：直接运行main方法
 */
public class NuonuoInvoiceTest {

    // ==================== 当前项目配置（请确认是否正确）====================
    // private static final String URL = "https://sandbox.nuonuo.com/open/v1/services"; // 沙箱环境
    private static final String URL = "https://sdk.nuonuo.com/open/v1/services"; // 正式环境

    private static final String APP_KEY = "78607195";
    private static final String APP_SECRET = "26A860C451744A21";  // 从.env读取的正确值
    private static final String ACCESS_TOKEN = "77f21f617f87135fcd97ef1ueud3dxdi";
    private static final String TAX_NUM = "339901999999199";
    private static final String SALER_NAME = "新光";

    // ==================== 测试开关 ====================
    /**
     * 测试模式：
     * 1 - 使用项目当前实现的报文格式
     * 2 - 使用官方示例的报文格式（精简版）
     * 3 - 使用航信NEW的报文格式
     */
    private static final int TEST_MODE = 1;

    public static void main(String[] args) {
        try {
            System.out.println("========================================");
            System.out.println("诺诺开票接口测试");
            System.out.println("测试模式: " + TEST_MODE);
            System.out.println("========================================\n");

            // 1. 构建请求
            String content = buildContent();
            System.out.println("【请求报文 content】");
            System.out.println(formatJson(content));
            System.out.println();

            // 2. 调用接口
            String result = sendRequest(content);

            // 3. 输出结果
            System.out.println("\n【响应结果】");
            System.out.println(formatJson(result));

        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 根据测试模式构建content
     */
    private static String buildContent() {
        JSONObject order = new JSONObject();

        // ========== 公共基础字段 ==========
        order.put("orderNo", "TEST" + System.currentTimeMillis());
        order.put("invoiceDate", "2026-03-16 12:00:00");
        order.put("invoiceType", "1");
        order.put("invoiceLine", "pc"); // 数电普票

        // ========== 销方信息 ==========
        order.put("salerTaxNum", TAX_NUM);
        order.put("salerName", SALER_NAME);

        // ========== 购方信息 ==========
        order.put("buyerName", "测试购方");
        order.put("buyerTaxNum", "");
        order.put("buyerPhone", "13800138000");
        order.put("email", "test@example.com");

        // ========== 推送方式 ==========
        order.put("pushMode", "2"); // 邮箱+手机

        // ========== 备注 ==========
        order.put("remark", "测试开票");

        // ========== 商品明细 ==========
        JSONObject detail = new JSONObject();
        detail.put("goodsCode", "3040602040000000000"); // 经营租赁服务
        detail.put("goodsName", "测试商品");
        detail.put("unit", "次");
        detail.put("num", "1");
        detail.put("price", "100.00");
        detail.put("taxRate", "0.06");
        detail.put("withTaxFlag", "1");
        detail.put("taxExcludedAmount", "94.34");
        detail.put("tax", "5.66");
        detail.put("taxIncludedAmount", "100.00");
        order.put("invoiceDetail", new JSONObject[]{detail});

        // ========== 根据模式添加额外字段 ==========
        if (TEST_MODE == 1) {
            // 模式1：项目当前实现（精简版）
            order.put("listFlag", "0");
            order.put("naturalPersonFlag", "0");
            order.put("showCheckerType", "0");
            order.put("showBankAccountType", "0");
            order.put("extensionNumber", "923");

        } else if (TEST_MODE == 2) {
            // 模式2：官方示例格式（添加更多字段）
            order.put("listFlag", "0");
            order.put("naturalPersonFlag", "0");
            order.put("showCheckerType", "0");
            order.put("showAddressTelType", "0");
            order.put("showBankAccountType", "0");
            order.put("extensionNumber", "0");

            // 添加商品明细额外字段
            detail.put("invoiceLineProperty", "0");
            detail.put("favouredPolicyFlag", "0");
            detail.put("deduction", "0");
            detail.put("zeroRateFlag", "");

        } else if (TEST_MODE == 3) {
            // 模式3：航信NEW格式（完整版）
            order.put("listFlag", "0");
            order.put("naturalPersonFlag", "0");
            order.put("showCheckerType", "1");
            order.put("showBankAccountType", "2");

            // 销方完整信息
            order.put("salerTel", "0512-88888888");
            order.put("salerAddress", "江苏省苏州市测试地址");
            order.put("salerAccount", "中国工商银行 1234567890");

            // 开票人信息
            order.put("clerk", "测试开票人");
            order.put("payee", "测试收款人");
            order.put("checker", "测试复核人");

            // 商品明细完整字段
            detail.put("invoiceLineProperty", "0");
            detail.put("favouredPolicyFlag", "0");
            detail.put("deduction", "0");
            detail.put("zeroRateFlag", "0");
            detail.put("specType", "");
            detail.put("selfCode", "");
        }

        JSONObject content = new JSONObject();
        content.put("order", order);
        return content.toJSONString();
    }

    /**
     * 发送请求（模拟官方SDK调用方式）
     */
    private static String sendRequest(String content) throws Exception {
        // 1. 生成公共参数
        String senid = UUID.randomUUID().toString().replace("-", "");
        String nonce = generateNonce();
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String method = "nuonuo.OpeMplatform.requestBillingNew";

        // 2. 计算签名
        String sign = generateSign(APP_SECRET, nonce, timestamp, senid, APP_KEY);

        // 3. 构建完整请求体
        JSONObject body = new JSONObject();
        body.put("senid", senid);
        body.put("nonce", nonce);
        body.put("timestamp", timestamp);
        body.put("appkey", APP_KEY);
        body.put("order", JSON.parseObject(content).get("order"));

        String requestBody = body.toJSONString();

        // 4. 打印请求信息
        System.out.println("【请求URL】" + URL);
        System.out.println("\n【请求Headers】");
        System.out.println("Content-Type: application/json;charset=UTF-8");
        System.out.println("X-Nuonuo-Sign: " + sign);
        System.out.println("accessToken: " + ACCESS_TOKEN);
        System.out.println("userTax: " + TAX_NUM);
        System.out.println("method: " + method);
        System.out.println("\n【签名计算】");
        System.out.println("原文 = " + APP_SECRET + " + " + nonce + " + " + timestamp + " + " + senid + " + " + APP_KEY);
        System.out.println("结果 = " + sign);
        System.out.println("\n【请求Body】");
        System.out.println(formatJson(requestBody));

        // 5. 发送HTTP请求
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(URL).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
        conn.setRequestProperty("X-Nuonuo-Sign", sign);
        conn.setRequestProperty("accessToken", ACCESS_TOKEN);
        conn.setRequestProperty("userTax", TAX_NUM);
        conn.setRequestProperty("method", method);
        conn.setDoOutput(true);
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(30000);

        try (java.io.OutputStream os = conn.getOutputStream()) {
            os.write(requestBody.getBytes(StandardCharsets.UTF_8));
        }

        int responseCode = conn.getResponseCode();
        System.out.println("\n【HTTP状态码】" + responseCode);

        java.io.InputStream is = responseCode == 200 ? conn.getInputStream() : conn.getErrorStream();
        try (java.io.BufferedReader br = new java.io.BufferedReader(
                new java.io.InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    /**
     * 生成签名（SHA256大写）
     */
    private static String generateSign(String appSecret, String nonce, String timestamp,
                                        String senid, String appKey) throws Exception {
        String raw = appSecret + nonce + timestamp + senid + appKey;
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString().toUpperCase();
    }

    /**
     * 生成8位随机数字
     */
    private static String generateNonce() {
        java.util.Random random = new java.util.Random();
        StringBuilder sb = new StringBuilder();
        sb.append(1 + random.nextInt(9));
        for (int i = 0; i < 7; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    /**
     * 格式化JSON
     */
    private static String formatJson(String json) {
        try {
            Object obj = JSON.parse(json);
            return JSON.toJSONString(obj, true);
        } catch (Exception e) {
            return json;
        }
    }
}
