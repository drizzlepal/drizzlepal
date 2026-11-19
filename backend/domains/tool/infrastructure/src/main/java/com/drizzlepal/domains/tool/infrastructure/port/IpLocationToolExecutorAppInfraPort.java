package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.commons.geoip.GeoIpResolver;
import com.drizzlepal.commons.geoip.GeoIpResult;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * IP 归属地查询工具执行器（离线版，复用 commons/geoip 双库解析）。
 *
 * <p>支持两种查询方式：</p>
 * <ul>
 *   <li>查询指定 IP：传入 {@code ip} 参数，返回该 IP 的地理位置与运营商信息。</li>
 *   <li>查询当前客户端 IP：前端不传 {@code ip} 参数（或传 {@code self}/current），
 *   由调用方（Controller）在请求头 {@code X-Forwarded-For}/{@code X-Real-IP}
 *   中解析客户端 IP 后传入。</li>
 * </ul>
 *
 * <p>底层复用 {@link GeoIpResolver}（国内 ip2region + 国外 MaxMind GeoLite2），
 * 全程零公网依赖，不发起任何外部 HTTP 请求。</p>
 */
@Component
public class IpLocationToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** 工具标识编码。 */
    private static final String CODE = "ip-location";

    /** IPv4 地址正则模式。 */
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");

    /** IPv6 地址正则模式。 */
    private static final Pattern IPV6_PATTERN = Pattern.compile(
            "^(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$|^::1$|^::$|^(?:[0-9a-fA-F]{1,4}:){1,7}:$|^(?:[0-9a-fA-F]{1,4}:){1,6}:[0-9a-fA-F]{1,4}$"
                    + "^(?:[0-9a-fA-F]{1,4}:){1,5}(:[0-9a-fA-F]{1,4}){1,2}$|^(?:[0-9a-fA-F]{1,4}:){1,4}(:[0-9a-fA-F]{1,4}){1,3}$|^(?:[0-9a-fA-F]{1,4}:){1,3}(:[0-9a-fA-F]{1,4}){1,4}$"
                    + "^(?:[0-9a-fA-F]{1,4}:){1,2}(:[0-9a-fA-F]{1,4}){1,5}$|^[0-9a-fA-F]{1,4}:(?:(:[0-9a-fA-F]{1,4}){1,6})$|^:(?:(:[0-9a-fA-F]{1,4}){1,7}|:)$");

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String ip = ExecutorParamsDomainInfraPort.str(params, "ip");
        if (ip == null || ip.isBlank() || "self".equalsIgnoreCase(ip) || "current".equalsIgnoreCase(ip)) {
            throw new ToolExecutionExceptionDomainException("请提供 IP 地址参数（ip），例如 {\"ip\": \"8.8.8.8\"}");
        }
        ip = ip.trim();
        if (!isValidIp(ip)) {
            throw new ToolExecutionExceptionDomainException("无效的 IP 地址: " + ip);
        }

        try {
            GeoIpResult result = GeoIpResolver.resolve(ip);
            return toResult(result, ip);
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("IP 归属地查询失败: " + ex.getMessage(), ex);
        }
    }

    private boolean isValidIp(String ip) {
        return IPV4_PATTERN.matcher(ip).matches() || IPV6_PATTERN.matcher(ip).matches();
    }

    /**
     * 将 GeoIpResult 转换为工具执行器标准输出格式（兼容旧版输出字段）。
     * 格式：country, countryCode, region, regionName, city, district, lat, lon, timezone, isp, org, as, query
     */
    private Map<String, Object> toResult(GeoIpResult geoResult, String requestedIp) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ip", requestedIp);

        if (geoResult == null || geoResult.getCountry() == null) {
            result.put("status", "fail");
            result.put("message", "未找到该 IP 的归属地信息");
            result.put("found", false);
            return result;
        }

        result.put("status", "success");
        result.put("country", geoResult.getCountry());
        result.put("countryCode", countryCode(geoResult.getCountry()));
        result.put("region", ""); // ip2region 的 region 字段通常为空（保留字段）
        result.put("regionName", geoResult.getProvince()); // 真正的省份
        result.put("city", geoResult.getCity());
        result.put("district", ""); // 双库方案不提供区县
        result.put("lat", 0.0);
        result.put("lon", 0.0);
        result.put("timezone", timezoneForCountry(geoResult.getCountry()));
        result.put("isp", ""); // 双库方案不提供 ISP
        result.put("org", "");
        result.put("as", "");
        result.put("query", requestedIp);
        result.put("found", true);
        return result;
    }

    /** 简单的国家代码映射。 */
    private String countryCode(String country) {
        if (country == null) {
            return "";
        }
        return switch (country) {
            case "中国" -> "CN";
            case "美国" -> "US";
            case "日本" -> "JP";
            case "韩国" -> "KR";
            case "新加坡" -> "SG";
            case "香港" -> "HK";
            case "澳门" -> "MO";
            case "台湾" -> "TW";
            default -> "";
        };
    }

    /** 简单的时区映射。 */
    private String timezoneForCountry(String country) {
        if (country == null) {
            return "";
        }
        return switch (country) {
            case "中国" -> "Asia/Shanghai";
            case "美国" -> "America/New_York";
            case "日本" -> "Asia/Tokyo";
            case "韩国" -> "Asia/Seoul";
            case "新加坡" -> "Asia/Singapore";
            case "香港" -> "Asia/Hong_Kong";
            case "澳门" -> "Asia/Macau";
            case "台湾" -> "Asia/Taipei";
            default -> "";
        };
    }
}