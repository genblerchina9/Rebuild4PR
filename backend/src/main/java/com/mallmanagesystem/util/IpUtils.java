package com.mallmanagesystem.util;

import lombok.extern.slf4j.Slf4j;

import javax.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * IP工具类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Slf4j
public class IpUtils {

    /**
     * 获取客户端IP
     *
     * @param request 请求对象
     * @return IP地址
     */
    public static String getIpAddress(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }

        String ip = request.getHeader("x-forwarded-for");
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Forwarded-For");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }

    /**
     * 获取本机IP
     *
     * @return 本机IP
     */
    public static String getLocalIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            log.error("获取本机IP失败", e);
            return "127.0.0.1";
        }
    }

    /**
     * 判断是否为内网IP
     *
     * @param ip IP地址
     * @return 是否为内网IP
     */
    public static boolean isInternalIp(String ip) {
        if (ip == null || ip.length() == 0 || "unknown".equalsIgnoreCase(ip)) {
            return false;
        }

        // 将IP转换为数字
        long ipNum = ipToLong(ip);

        // 内网IP段
        // 10.0.0.0 - 10.255.255.255
        boolean a = ipNum >= ipToLong("10.0.0.0") && ipNum <= ipToLong("10.255.255.255");
        // 172.16.0.0 - 172.31.255.255
        boolean b = ipNum >= ipToLong("172.16.0.0") && ipNum <= ipToLong("172.31.255.255");
        // 192.168.0.0 - 192.168.255.255
        boolean c = ipNum >= ipToLong("192.168.0.0") && ipNum <= ipToLong("192.168.255.255");
        // 127.0.0.0 - 127.255.255.255
        boolean d = ipNum >= ipToLong("127.0.0.0") && ipNum <= ipToLong("127.255.255.255");

        return a || b || c || d;
    }

    /**
     * IP地址转换为长整型
     *
     * @param ip IP地址
     * @return 长整型
     */
    private static long ipToLong(String ip) {
        String[] parts = ip.split("\\.");
        long result = 0;
        for (int i = 0; i < 4; i++) {
            result += Long.parseLong(parts[3 - i]) << (i * 8);
        }
        return result;
    }

    /**
     * 根据IP获取地理位置（简化版本）
     * 实际项目中可以使用IP地址库或第三方服务
     *
     * @param ip IP地址
     * @return 地理位置
     */
    public static String getLocationByIp(String ip) {
        if (ip == null || ip.length() == 0) {
            return "未知";
        }

        // 内网IP
        if (isInternalIp(ip)) {
            return "内网IP";
        }

        // 简化的IP地理位置判断（实际项目中应该使用专业的IP地址库）
        if (ip.startsWith("8.8.") || ip.startsWith("1.1.")) {
            return "谷歌DNS";
        } else if (ip.startsWith("114.")) {
            return "中国电信";
        } else if (ip.startsWith("119.")) {
            return "中国电信";
        } else if (ip.startsWith("123.")) {
            return "中国联通";
        } else if (ip.startsWith("183.")) {
            return "中国联通";
        } else if (ip.startsWith("218.")) {
            return "中国电信";
        } else if (ip.startsWith("222.")) {
            return "中国电信";
        } else if (ip.startsWith("223.")) {
            return "中国联通";
        } else {
            return "未知地区";
        }
    }

    /**
     * 验证IP地址格式是否正确
     *
     * @param ip IP地址
     * @return 是否正确
     */
    public static boolean isValidIp(String ip) {
        if (ip == null || ip.length() == 0) {
            return false;
        }

        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return false;
        }

        try {
            for (String part : parts) {
                int num = Integer.parseInt(part);
                if (num < 0 || num > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 获取IP地址的网段
     *
     * @param ip IP地址
     * @return 网段
     */
    public static String getIpSegment(String ip) {
        if (!isValidIp(ip)) {
            return "";
        }

        String[] parts = ip.split("\\.");
        return parts[0] + "." + parts[1] + "." + parts[2] + ".0";
    }
}