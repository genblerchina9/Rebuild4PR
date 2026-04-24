package com.mallmanagesystem.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.net.HttpURLConnection;
import java.net.URL;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IP 地址归属地查询工具
 * 使用 ip-api.com 免费 API（限 45 次/分钟）
 * 带本地缓存避免重复查询
 */
@Slf4j
public class IpRegionUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ConcurrentHashMap<String, String> CACHE = new ConcurrentHashMap<>();

    /**
     * 查询 IP 归属地
     * @param ip IP 地址
     * @return 归属地字符串，如 "中国 北京市" 或 "内网"
     */
    public static String getRegion(String ip) {
        if (ip == null || ip.isEmpty()) {
            return "";
        }
        // 内网 IP 直接返回
        if (isInternalIp(ip)) {
            return "内网";
        }
        // 查缓存
        String cached = CACHE.get(ip);
        if (cached != null) {
            return cached;
        }
        // 调用在线 API
        try {
            String result = queryIpApi(ip);
            CACHE.put(ip, result);
            return result;
        } catch (Exception e) {
            log.warn("IP归属地查询失败 ip={}: {}", ip, e.getMessage());
            return "";
        }
    }

    private static boolean isInternalIp(String ip) {
        return "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "localhost".equalsIgnoreCase(ip)
                || ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.16.")
                || ip.startsWith("172.17.") || ip.startsWith("172.18.") || ip.startsWith("172.19.")
                || ip.startsWith("172.20.") || ip.startsWith("172.21.") || ip.startsWith("172.22.")
                || ip.startsWith("172.23.") || ip.startsWith("172.24.") || ip.startsWith("172.25.")
                || ip.startsWith("172.26.") || ip.startsWith("172.27.") || ip.startsWith("172.28.")
                || ip.startsWith("172.29.") || ip.startsWith("172.30.") || ip.startsWith("172.31.");
    }

    private static String queryIpApi(String ip) throws Exception {
        String urlStr = "http://ip-api.com/json/" + ip + "?lang=zh-CN&fields=status,country,regionName,city";
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(3000);
        conn.setRequestMethod("GET");

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new RuntimeException("HTTP " + code);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();

        JsonNode node = MAPPER.readTree(sb.toString());
        if (!"success".equals(node.path("status").asText())) {
            return "";
        }

        String country = node.path("country").asText("");
        String region = node.path("regionName").asText("");
        String city = node.path("city").asText("");

        StringBuilder result = new StringBuilder();
        if (!country.isEmpty()) {
            result.append(country);
        }
        if (!region.isEmpty() && !region.equals(country)) {
            if (result.length() > 0) result.append(" ");
            result.append(region);
        }
        if (!city.isEmpty() && !city.equals(region)) {
            if (result.length() > 0) result.append(" ");
            result.append(city);
        }
        return result.toString();
    }
}
