package com.mallmanagesystem.invoice.baiwangqingyun;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * 百望青云 SM4 工具类测试
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-17
 */
public class QingyunSM4UtilTest {

    /**
     * 测试密钥生成
     * 使用文档中的测试数据验证
     */
    @Test
    public void testGenerateKey() {
        // 文档中的测试数据
        String appSecret = "113cf43d-2b79-43ab-99d8-ebe9387b526e";
        String expectedKey = "61376133373030346430346236383364";

        String generatedKey = QingyunSM4Util.generateKey(appSecret);

        System.out.println("=== 密钥生成测试 ===");
        System.out.println("appSecret: " + appSecret);
        System.out.println("期望密钥: " + expectedKey);
        System.out.println("生成密钥: " + generatedKey);
        System.out.println("匹配结果: " + expectedKey.equals(generatedKey));

        assertEquals("密钥生成结果与文档不一致", expectedKey, generatedKey);
    }

    /**
     * 测试 SM4 加解密
     */
    @Test
    public void testEncryptAndDecrypt() {
        String appSecret = "113cf43d-2b79-43ab-99d8-ebe9387b526e";
        String key = QingyunSM4Util.generateKey(appSecret);

        // 测试数据
        String originalData = "{\"orderNo\":\"ORDER001\",\"buyerName\":\"测试购方\"}";

        // 加密
        String encrypted = QingyunSM4Util.encrypt(key, originalData);
        System.out.println("\n=== 加解密测试 ===");
        System.out.println("原始数据: " + originalData);
        System.out.println("加密结果: " + encrypted);
        assertNotNull("加密结果不应为空", encrypted);

        // 解密
        String decrypted = QingyunSM4Util.decrypt(key, encrypted);
        System.out.println("解密结果: " + decrypted);
        assertEquals("解密后应与原始数据一致", originalData, decrypted);
    }

    /**
     * 测试文档中的示例加密
     * 请求体示例：
     * {"orderNo":"11111113334","orderDateTime":"2024-10-31 16:29:07","taxNo":"9933666666666666QY","buyerName":"王强",
     * "invoiceType":"1","invoiceTypeCode":"02","priceTaxMark":"0","invoiceDetailList":
     * [{"goodsName":"皮山城","goodsPersonalCode":"000","goodsQuantity":"10","goodsPrice":"1","goodsTaxRate":"0"}]}
     */
    @Test
    public void testDocumentExample() {
        String appSecret = "113cf43d-2b79-43ab-99d8-ebe9387b526e";
        String key = QingyunSM4Util.generateKey(appSecret);

        // 文档中的示例请求数据
        String requestData = "{\"orderNo\":\"11111113334\",\"orderDateTime\":\"2024-10-31 16:29:07\"," +
                "\"taxNo\":\"9933666666666666QY\",\"buyerName\":\"王强\",\"invoiceType\":\"1\"," +
                "\"invoiceTypeCode\":\"02\",\"priceTaxMark\":\"0\"," +
                "\"invoiceDetailList\":[{\"goodsName\":\"皮山城\",\"goodsPersonalCode\":\"000\"," +
                "\"goodsQuantity\":\"10\",\"goodsPrice\":\"1\",\"goodsTaxRate\":\"0\"}]}";

        System.out.println("\n=== 文档示例测试 ===");
        System.out.println("请求数据: " + requestData);

        String encrypted = QingyunSM4Util.encrypt(key, requestData);
        System.out.println("加密结果: " + encrypted);

        String decrypted = QingyunSM4Util.decrypt(key, encrypted);
        System.out.println("解密结果: " + decrypted);

        assertEquals("加解密应可逆", requestData, decrypted);
    }

    /**
     * 测试密钥验证
     */
    @Test
    public void testValidateKey() {
        // 有效密钥（32位十六进制）
        String validKey = "61376133373030346430346236383364";
        assertTrue("有效的密钥应通过验证", QingyunSM4Util.validateKey(validKey));

        // 无效密钥（长度不对）
        String invalidKey1 = "613761333730303464303462363833";
        assertFalse("长度不对的密钥应验证失败", QingyunSM4Util.validateKey(invalidKey1));

        // 无效密钥（包含非十六进制字符）
        String invalidKey2 = "6137613337303034643034623638336g";
        assertFalse("包含非法字符的密钥应验证失败", QingyunSM4Util.validateKey(invalidKey2));

        // 空密钥
        assertFalse("空密钥应验证失败", QingyunSM4Util.validateKey(""));
        assertFalse("null密钥应验证失败", QingyunSM4Util.validateKey(null));
    }

    /**
     * 测试空值异常处理
     */
    @Test(expected = IllegalArgumentException.class)
    public void testEncryptWithNullKey() {
        QingyunSM4Util.encrypt(null, "test data");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testEncryptWithNullData() {
        QingyunSM4Util.encrypt("61376133373030346430346236383364", null);
    }
}
