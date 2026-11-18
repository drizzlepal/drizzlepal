package com.drizzlepal.domains.auth.domain.model.valueobject;

import java.util.regex.Pattern;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 单条登录 IP 白名单规则：单 IP、CIDR 网段或 IPv4 闭区间。
 *
 * <p>
 * 解析入参只接受 IP 字面量（先过正则再交给 {@link java.net.InetAddress}），
 * 不吃主机名，避免把配置写成域名时触发 DNS 解析。
 * </p>
 */
public class LoginIpRangeDomainValueObj implements DomainValueObject {

    /** IPv4 字面量：四段十进制。 */
    private static final Pattern IPV4_PATTERN = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");

    /** IPv6 字面量：只允许十六进制、冒号和点（兼容 IPv4 结尾的混合写法）。 */
    private static final Pattern IPV6_PATTERN = Pattern.compile("^[0-9a-fA-F:.]+$");

    /** 网段起始地址（规范化后的字节）。 */
    private final byte[] network;

    /** 前缀长度（bit）；IPv4 区间规则为 32。 */
    private final int prefixBits;

    /** 是否 IPv4 闭区间规则。 */
    private final boolean range;

    /** 区间结束地址（仅区间规则有意义）。 */
    private final long rangeEnd;

    private LoginIpRangeDomainValueObj(byte[] network, int prefixBits, boolean range, long rangeEnd) {
        this.network = network;
        this.prefixBits = prefixBits;
        this.range = range;
        this.rangeEnd = rangeEnd;
    }

    /**
     * 解析单条规则。
     *
     * @param token 原始条目，如 {@code 10.0.0.0/8}、{@code 192.168.1.10}、{@code 172.16.0.1-172.16.0.9}
     * @return 规则对象；无法识别时返回 null
     */
    public static LoginIpRangeDomainValueObj parse(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String text = token.trim();
        int dash = text.indexOf('-');
        if (dash > 0 && !text.contains(":") && !text.contains("/")) {
            return parseIpv4Range(text.substring(0, dash).trim(), text.substring(dash + 1).trim());
        }
        int slash = text.indexOf('/');
        if (slash > 0) {
            byte[] base = parseAddress(text.substring(0, slash).trim());
            int bits = parsePrefix(text.substring(slash + 1).trim(), base);
            return base == null || bits < 0 ? null : new LoginIpRangeDomainValueObj(base, bits, false, 0L);
        }
        byte[] single = parseAddress(text);
        return single == null ? null : new LoginIpRangeDomainValueObj(single, single.length * 8, false, 0L);
    }

    private static LoginIpRangeDomainValueObj parseIpv4Range(String start, String end) {
        byte[] from = parseAddress(start);
        byte[] to = parseAddress(end);
        if (from == null || to == null || from.length != 4 || to.length != 4) {
            return null;
        }
        long fromValue = toUnsignedLong(from);
        long toValue = toUnsignedLong(to);
        if (fromValue > toValue) {
            return null;
        }
        return new LoginIpRangeDomainValueObj(from, 32, true, toValue);
    }

    private static int parsePrefix(String text, byte[] base) {
        if (base == null) {
            return -1;
        }
        try {
            int bits = Integer.parseInt(text);
            return bits >= 0 && bits <= base.length * 8 ? bits : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 判断客户端地址是否命中本条规则。
     *
     * @param address 已规范化的客户端地址
     * @return 命中为 true
     */
    public boolean matches(byte[] address) {
        if (address == null) {
            return false;
        }
        if (range) {
            if (address.length != 4) {
                return false;
            }
            long value = toUnsignedLong(address);
            return value >= toUnsignedLong(network) && value <= rangeEnd;
        }
        if (address.length != network.length) {
            return false;
        }
        int fullBytes = prefixBits / 8;
        int remainingBits = prefixBits % 8;
        for (int index = 0; index < fullBytes; index++) {
            if (address[index] != network[index]) {
                return false;
            }
        }
        if (remainingBits == 0) {
            return true;
        }
        int mask = (0xFF << (8 - remainingBits)) & 0xFF;
        return (address[fullBytes] & mask) == (network[fullBytes] & mask);
    }

    /**
     * 解析 IP 字面量为字节数组；IPv4-mapped IPv6（{@code ::ffff:a.b.c.d}）归一化为 4 字节，
     * 使同一地址的两种写法彼此匹配。允许 {@code 1.2.3.4:5678}、{@code [::1]:8080} 这类带端口写法。
     *
     * @param ip IP 字面量
     * @return 规范化字节数组；非法或为空时返回 null
     */
    public static byte[] parseAddress(String ip) {
        if (ip == null || ip.isBlank()) {
            return null;
        }
        String text = stripPort(ip.trim());
        boolean ipv4 = IPV4_PATTERN.matcher(text).matches();
        boolean ipv6 = !ipv4 && text.contains(":") && IPV6_PATTERN.matcher(text).matches();
        if (!ipv4 && !ipv6) {
            return null;
        }
        byte[] raw;
        try {
            raw = java.net.InetAddress.getByName(text).getAddress();
        } catch (Exception e) {
            return null;
        }
        if (raw.length == 16 && isIpv4Mapped(raw)) {
            byte[] ipv4Bytes = new byte[4];
            System.arraycopy(raw, 12, ipv4Bytes, 0, 4);
            return ipv4Bytes;
        }
        return raw;
    }

    private static String stripPort(String text) {
        if (text.startsWith("[")) {
            int end = text.indexOf(']');
            return end > 0 ? text.substring(1, end) : text;
        }
        int firstColon = text.indexOf(':');
        if (firstColon > 0 && firstColon == text.lastIndexOf(':') && text.indexOf('.') > 0) {
            return text.substring(0, firstColon);
        }
        return text;
    }

    private static boolean isIpv4Mapped(byte[] raw) {
        for (int index = 0; index < 10; index++) {
            if (raw[index] != 0) {
                return false;
            }
        }
        return raw[10] == (byte) 0xFF && raw[11] == (byte) 0xFF;
    }

    private static long toUnsignedLong(byte[] address) {
        long value = 0;
        for (byte b : address) {
            value = (value << 8) | (b & 0xFFL);
        }
        return value;
    }

}
