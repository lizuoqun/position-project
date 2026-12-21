package com.example.position.common;

import jakarta.servlet.http.HttpServletRequest;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.regex.Pattern;

/**
 * 客户端 IP 解析工具：全系统统一以 IPv4 形式记录客户端地址。
 * <ul>
 *     <li>解析优先级：X-Forwarded-For 链首有效值 → X-Real-IP → getRemoteAddr</li>
 *     <li>IPv6 回环（::1、0:0:0:0:0:0:0:1 等）统一归一为 127.0.0.1</li>
 *     <li>IPv4-mapped / IPv4-compatible IPv6（如 ::ffff:1.2.3.4、::ffff:7f00:1）统一转为 IPv4</li>
 *     <li>自动去掉方括号、端口与 IPv6 zone（[::1]:8080、fe80::1%eth0）</li>
 *     <li>无法转为 IPv4 的纯 IPv6 地址保留原值（无法凭空生成 IPv4）</li>
 * </ul>
 */
public final class IpUtils {

    public static final String IPV4_LOOPBACK = "127.0.0.1";
    private static final String UNKNOWN = "unknown";

    /** IPv6 字面量简单校验，避免 InetAddress 对非字面量触发 DNS 解析 */
    private static final Pattern IPV6_LITERAL = Pattern.compile("^[0-9a-fA-F:.]+$");

    private IpUtils() {
    }

    /** 从请求中解析客户端 IPv4 地址（已归一化） */
    public static String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ip = firstValidIp(request.getHeader("X-Forwarded-For"));
        if (ip == null) {
            ip = firstValidIp(request.getHeader("X-Real-IP"));
        }
        if (ip == null) {
            ip = request.getRemoteAddr();
        }
        return normalizeIp(ip);
    }

    /** 取逗号分隔的 IP 链中第一个有效值，跳过 unknown / 空值 */
    public static String firstValidIp(String chain) {
        if (chain == null || chain.isBlank()) {
            return null;
        }
        for (String part : chain.split(",")) {
            String candidate = part.trim();
            if (isValidIp(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    public static boolean isValidIp(String value) {
        return value != null && !value.isBlank() && !UNKNOWN.equalsIgnoreCase(value);
    }

    /**
     * 归一化 IP 为 IPv4 展示形式
     */
    public static String normalizeIp(String ip) {
        if (ip == null || ip.isBlank()) {
            return ip;
        }
        String value = ip.trim();
        if (UNKNOWN.equalsIgnoreCase(value)) {
            return value;
        }
        // 去掉方括号：[::1]:8080 / [::1]
        if (value.startsWith("[")) {
            int end = value.indexOf(']');
            if (end > 0) {
                value = value.substring(1, end);
            }
        }
        // 去掉 IPv6 zone：fe80::1%eth0
        int zoneIndex = value.indexOf('%');
        if (zoneIndex > 0) {
            value = value.substring(0, zoneIndex);
        }

        if (value.contains(":")) {
            // 内嵌点分 IPv4 的形式：::ffff:1.2.3.4、::1.2.3.4 等
            int lastColon = value.lastIndexOf(':');
            String tail = value.substring(lastColon + 1);
            if (tail.contains(".") && isIpv4Literal(tail)) {
                return tail;
            }
            // 用 InetAddress 解析 IPv6 字面量，处理压缩写法的回环与 IPv4-mapped 地址
            String converted = tryConvertIpv6Literal(value);
            if (converted != null) {
                return converted;
            }
        }
        // 去掉 IPv4 后附带的端口（1.2.3.4:8080）
        if (value.indexOf(':') < 0 && value.contains(".")) {
            return value;
        }
        return value;
    }

    private static String tryConvertIpv6Literal(String value) {
        if (!IPV6_LITERAL.matcher(value).matches()) {
            return null;
        }
        try {
            InetAddress address = InetAddress.getByName(value);
            byte[] bytes = address.getAddress();
            if (address instanceof Inet4Address) {
                return address.getHostAddress();
            }
            if (bytes.length == 16) {
                // IPv4-mapped ::ffff:a.b.c.d
                if (bytes[10] == (byte) 0xff && bytes[11] == (byte) 0xff) {
                    return toIpv4(bytes);
                }
                // IPv4-compatible ::a.b.c.d / 纯 IPv6 回环 ::1（前 10 字节为 0）
                if (isAllZero(bytes, 0, 10)) {
                    if (isAllZero(bytes, 10, 5) && bytes[15] == 1) {
                        return IPV4_LOOPBACK;
                    }
                    // 优先按点分形式解析，其余按 IPv4-compatible 转换（排除 0.0.0.x）
                    if (bytes[12] != 0) {
                        return toIpv4(bytes);
                    }
                }
            }
        } catch (Exception ignored) {
            // 非法 IPv6 字面量，保持原值
        }
        return null;
    }

    private static String toIpv4(byte[] bytes) {
        return (bytes[12] & 0xff) + "." + (bytes[13] & 0xff) + "." + (bytes[14] & 0xff) + "." + (bytes[15] & 0xff);
    }

    private static boolean isAllZero(byte[] bytes, int from, int len) {
        for (int i = from; i < from + len; i++) {
            if (bytes[i] != 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isIpv4Literal(String value) {
        String[] parts = value.split("\\.", -1);
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) {
                return false;
            }
            for (int i = 0; i < part.length(); i++) {
                if (!Character.isDigit(part.charAt(i))) {
                    return false;
                }
            }
            int n = Integer.parseInt(part);
            if (n > 255) {
                return false;
            }
        }
        return true;
    }
}
