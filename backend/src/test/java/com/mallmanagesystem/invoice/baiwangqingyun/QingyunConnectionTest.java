package com.mallmanagesystem.invoice.baiwangqingyun;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * 百望青云连接测试
 */
public class QingyunConnectionTest {

    @Test
    public void testSM4KeyGeneration() {
        String appSecret = "65a814c7-37a0-4bd8-8e25-9a7addca4359";
        String key = QingyunSM4Util.generateKey(appSecret);

        System.out.println("=== SM4 密钥生成测试 ===");
        System.out.println("AppSecret: " + appSecret);
        System.out.println("生成密钥: " + key);
        System.out.println("密钥长度: " + key.length());

        assertEquals("密钥应为32位", 32, key.length());
        assertTrue("密钥应为16进制", key.matches("[0-9a-f]+"));
    }

    @Test
    public void testSM4EncryptionDecryption() {
        String appSecret = "65a814c7-37a0-4bd8-8e25-9a7addca4359";
        String key = QingyunSM4Util.generateKey(appSecret);
        String testData = "{\"orderNo\":\"TEST001\"}";

        String encrypted = QingyunSM4Util.encrypt(key, testData);
        String decrypted = QingyunSM4Util.decrypt(key, encrypted);

        System.out.println("\n=== SM4 加解密测试 ===");
        System.out.println("原始: " + testData);
        System.out.println("加密: " + encrypted);
        System.out.println("解密: " + decrypted);

        assertEquals("加解密应一致", testData, decrypted);
    }

    public static void main(String[] args) {
        QingyunConnectionTest test = new QingyunConnectionTest();
        test.testSM4KeyGeneration();
        test.testSM4EncryptionDecryption();
        System.out.println("\n=== 测试完成 ===");
    }
}
