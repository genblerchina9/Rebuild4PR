package com.mallmanagesystem.invoice.baiwangqingyun;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SmUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.SM4;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

/**
 * 百望青云 SM4 加密工具类
 * <p>
 * 密钥生成规则：
 * 1. 对 appSecret 进行 MD5 加密（32位小写）
 * 2. 取 MD5 结果的前 16 位
 * 3. 将 16 位字符串转换为 16 进制
 * </p>
 *
 * 示例：
 * appSecret: 113cf43d-2b79-43ab-99d8-ebe9387b526e
 * MD5结果:   a17004d04b683d5a9f8d2b6ac5d93e1f（32位小写）
 * 取前16位:  a17004d04b683d5a
 * 转16进制:  61313730303464303462363833643561
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-17
 */
@Slf4j
public class QingyunSM4Util {

    private QingyunSM4Util() {
        // 工具类不允许实例化
    }

    /**
     * 生成 SM4 密钥
     * <p>
     * 规则：MD5(appSecret).toLowerCase().substring(0,16) 转16进制
     * </p>
     *
     * @param appSecret 应用密钥
     * @return 16进制密钥字符串（32位）
     */
    public static String generateKey(String appSecret) {
        if (StrUtil.isBlank(appSecret)) {
            throw new IllegalArgumentException("appSecret 不能为空");
        }

        // 1. MD5 加密，取小写
        String md5 = DigestUtil.md5Hex(appSecret).toLowerCase();

        // 2. 取前 16 位
        String keyStr = md5.substring(0, 16);

        // 3. 转换为 16 进制字符串
        String hexKey = HexUtil.encodeHexStr(keyStr.getBytes(StandardCharsets.UTF_8));

        log.debug("生成SM4密钥 - appSecret长度: {}, MD5: {}, 前16位: {}, 16进制密钥: {}",
                appSecret.length(), md5, keyStr, hexKey);

        return hexKey;
    }

    /**
     * SM4 加密（ECB模式）
     *
     * @param hexKey  16进制密钥字符串（32位）
     * @param data    明文数据
     * @return 16进制加密字符串
     */
    public static String encrypt(String hexKey, String data) {
        if (StrUtil.isBlank(hexKey)) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        if (StrUtil.isBlank(data)) {
            throw new IllegalArgumentException("待加密数据不能为空");
        }

        try {
            // 将16进制密钥转换为字节数组
            byte[] keyBytes = HexUtil.decodeHex(hexKey);

            // 创建 SM4 加密器（ECB模式）
            SM4 sm4 = SmUtil.sm4(keyBytes);

            // 加密并返回16进制字符串
            String encrypted = sm4.encryptHex(data, StandardCharsets.UTF_8);

            log.debug("SM4加密成功 - 明文长度: {}, 密文长度: {}", data.length(), encrypted.length());

            return encrypted;
        } catch (Exception e) {
            log.error("SM4加密失败 - 密钥: {}, 错误: {}", hexKey, e.getMessage(), e);
            throw new RuntimeException("SM4加密失败: " + e.getMessage(), e);
        }
    }

    /**
     * SM4 解密（ECB模式）
     *
     * @param hexKey        16进制密钥字符串（32位）
     * @param encryptedData 16进制加密字符串
     * @return 明文数据
     */
    public static String decrypt(String hexKey, String encryptedData) {
        if (StrUtil.isBlank(hexKey)) {
            throw new IllegalArgumentException("密钥不能为空");
        }
        if (StrUtil.isBlank(encryptedData)) {
            throw new IllegalArgumentException("待解密数据不能为空");
        }

        try {
            // 将16进制密钥转换为字节数组
            byte[] keyBytes = HexUtil.decodeHex(hexKey);

            // 创建 SM4 解密器（ECB模式）
            SM4 sm4 = SmUtil.sm4(keyBytes);

            // 解密
            String decrypted = sm4.decryptStr(encryptedData, StandardCharsets.UTF_8);

            log.debug("SM4解密成功 - 密文长度: {}, 明文长度: {}", encryptedData.length(), decrypted.length());

            return decrypted;
        } catch (Exception e) {
            log.error("SM4解密失败 - 密钥: {}, 错误: {}", hexKey, e.getMessage(), e);
            throw new RuntimeException("SM4解密失败: " + e.getMessage(), e);
        }
    }

    /**
     * 验证密钥是否有效
     *
     * @param hexKey 16进制密钥字符串
     * @return true=有效, false=无效
     */
    public static boolean validateKey(String hexKey) {
        if (StrUtil.isBlank(hexKey)) {
            return false;
        }
        // 16进制密钥应该是32位（16字节），且只包含十六进制字符
        if (hexKey.length() != 32) {
            return false;
        }
        // 验证是否为有效的十六进制字符串
        return hexKey.matches("[0-9a-fA-F]+");
    }

    /**
     * 测试入口（用于验证密钥生成）
     */
    public static void main(String[] args) {
        // 使用文档中的测试数据
        String appSecret = "113cf43d-2b79-43ab-99d8-ebe9387b526e";
        String expectedKey = "61376133373030346430346236383364";

        String generatedKey = generateKey(appSecret);

        System.out.println("=== 百望青云 SM4 密钥生成测试 ===");
        System.out.println("appSecret: " + appSecret);
        System.out.println("期望密钥: " + expectedKey);
        System.out.println("生成密钥: " + generatedKey);
        System.out.println("匹配结果: " + expectedKey.equals(generatedKey));

        // 测试加解密
        String testData = "{\"orderNo\":\"TEST001\"}";
        String encrypted = encrypt(generatedKey, testData);
        String decrypted = decrypt(generatedKey, encrypted);

        System.out.println("\n=== SM4 加解密测试 ===");
        System.out.println("原始数据: " + testData);
        System.out.println("加密结果: " + encrypted);
        System.out.println("解密结果: " + decrypted);
        System.out.println("加解密匹配: " + testData.equals(decrypted));
    }
}
