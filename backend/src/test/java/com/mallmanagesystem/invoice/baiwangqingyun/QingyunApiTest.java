package com.mallmanagesystem.invoice.baiwangqingyun;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * 百望青云 API 测试（独立运行，不需要 Spring 容器）
 */
public class QingyunApiTest {

    public static void main(String[] args) {
        // 从环境变量读取配置
        String baseUrl = System.getenv("BAIWANG_QINGYUN_URL");
        String appKey = System.getenv("BAIWANG_QINGYUN_APP_KEY");
        String appSecret = System.getenv("BAIWANG_QINGYUN_APP_SECRET");
        String taxNo = System.getenv("BAIWANG_QINGYUN_TAX_NO");

        System.out.println("=== 百望青云配置检查 ===");
        System.out.println("URL: " + baseUrl);
        System.out.println("AppKey: " + appKey);
        System.out.println("AppSecret: " + (StrUtil.isNotBlank(appSecret) ? appSecret.substring(0, 8) + "..." : "未配置"));
        System.out.println("税号: " + taxNo);

        if (StrUtil.isBlank(baseUrl) || StrUtil.isBlank(appKey) || StrUtil.isBlank(appSecret)) {
            System.err.println("\n配置不完整，无法测试接口");
            return;
        }

        // 生成 SM4 密钥
        String sm4Key = QingyunSM4Util.generateKey(appSecret);
        System.out.println("\nSM4密钥: " + sm4Key);

        // 构建测试请求
        Map<String, Object> request = new HashMap<>();
        request.put("orderNo", "TEST" + System.currentTimeMillis());
        request.put("orderDateTime", "2026-03-17 09:15:00");
        request.put("taxNo", taxNo);
        request.put("buyerName", "测试购方");
        request.put("invoiceType", "1");
        request.put("invoiceTypeCode", "02");
        request.put("priceTaxMark", "1");

        // 商品明细
        Map<String, Object> detail = new HashMap<>();
        detail.put("goodsName", "测试服务费");
        detail.put("goodsPersonalCode", "000");
        detail.put("goodsQuantity", "1");
        detail.put("goodsPrice", "100");
        detail.put("goodsTaxRate", "0.06");
        request.put("invoiceDetailList", new Map[]{detail});

        String jsonBody = JSON.toJSONString(request);
        System.out.println("\n请求明文: " + jsonBody);

        try {
            // 加密
            String encryptedData = QingyunSM4Util.encrypt(sm4Key, jsonBody);
            System.out.println("\n加密后长度: " + encryptedData.length());

            // 构建请求体
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("data", encryptedData);

            // 发送请求
            String url = baseUrl;
            if (!url.contains("/qing-yun/")) {
                url = url + "/qing-yun/invoice/query"; // 使用查询接口测试
            }

            System.out.println("\n请求URL: " + url);

            cn.hutool.http.HttpResponse response = cn.hutool.http.HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .header("appKey", appKey)
                    .header("taxNo", taxNo)
                    .body(JSON.toJSONString(requestBody))
                    .timeout(30000)
                    .execute();

            System.out.println("\nHTTP状态: " + response.getStatus());
            String responseBody = response.body();
            System.out.println("响应体: " + responseBody);

            // 解析响应
            JSONObject respJson = JSON.parseObject(responseBody);
            Boolean success = respJson.getBoolean("success");
            String code = respJson.getString("code");
            String message = respJson.getString("message");

            System.out.println("\n=== 接口响应 ===");
            System.out.println("success: " + success);
            System.out.println("code: " + code);
            System.out.println("message: " + message);

            // 如果有 data，解密
            String data = respJson.getString("data");
            if (StrUtil.isNotBlank(data)) {
                String decrypted = QingyunSM4Util.decrypt(sm4Key, data);
                System.out.println("解密后数据: " + decrypted);
            }

        } catch (Exception e) {
            System.err.println("请求失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
