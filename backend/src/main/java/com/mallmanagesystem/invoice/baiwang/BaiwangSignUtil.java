package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.crypto.digest.Digester;
import cn.hutool.core.util.StrUtil;

import java.nio.charset.StandardCharsets;

/**
 * 百旺签名工具类
 * <p>
 * 签名规则：SHA256(AppSecret + Nonce + Timestamp + RequestBody + Key)
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public class BaiwangSignUtil {

    /**
     * 生成签名
     *
     * @param appSecret  应用密钥
     * @param nonce      随机字符串
     * @param timestamp  时间戳（秒）
     * @param requestBody 请求体JSON字符串（无空格、无换行）
     * @param key        密钥
     * @return 大写签名值
     */
    public static String sign(String appSecret, String nonce, String timestamp, String requestBody, String key) {
        String raw = StrUtil.format("{}{}{}{}{}", appSecret, nonce, timestamp, requestBody, key);
        Digester digester = new Digester("SHA-256");
        return digester.digestHex(raw.getBytes(StandardCharsets.UTF_8)).toUpperCase();
    }

    /**
     * 生成32位随机字符串
     *
     * @return 随机字符串
     */
    public static String generateNonce() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder nonce = new StringBuilder();
        java.util.Random random = new java.util.Random();
        for (int i = 0; i < 32; i++) {
            nonce.append(chars.charAt(random.nextInt(chars.length())));
        }
        return nonce.toString();
    }

    /**
     * 生成秒级时间戳
     *
     * @return 时间戳字符串
     */
    public static String getTimestamp() {
        return String.valueOf(System.currentTimeMillis() / 1000);
    }
}