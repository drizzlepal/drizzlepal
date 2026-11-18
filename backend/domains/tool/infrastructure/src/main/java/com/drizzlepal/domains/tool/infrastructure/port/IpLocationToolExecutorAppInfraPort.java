package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * IP 归属地查询工具执行器。
 *
 * <p>支持两种查询方式：</p>
 * <ul>
 *   <li>查询指定 IP：传入 {@code ip} 参数，返回该 IP 的地理位置与运营商信息。</li>
 *   <li>查询当前客户端 IP：前端不传 {@code ip} 参数（或传 {@code self}/{}current{}），由调用方（Controller）
     *   在请求头 {@code X-Forwarded-For}/{@code X-Real-IP} 中解析客户端 IP 后传入。</li>
 * </ul>
 *
 * <p>底层调用公共免费 IP API {@code http://ip-api.com/json/} 获取地理位置信息，不依赖本地 IP 数据库。</p>
 */
@Component
public class IpLocationToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** 工具标识编码。 */
    private static final String CODE = "ip-location";

    /** IP 归属地查询 API 基础地址。 */
    private static final String API_BASE = "https://ip-api.com/json/";

    /** IPv4 地址正则模式。 */
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");

    /** IPv6 地址正则模式。 */
    private static final Pattern IPV6_PATTERN = Pattern.compile(
            "^(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$|^::1$|^::$|^(?:[0-9a-fA-F]{1,4}:){1,7}:$|^(?:[0-9a-fA-F]{1,4}:){1,6}:[0-9a-fA-F]{1,4}$"
            + "^(?:[0-9a-fA-F]{1,4}:){1,5}(:[0-9a-fA-F]{1,4}){1,2}$|^(?:[0-9a-fA-F]{1,4}:){1,4}(:[0-9a-fA-F]{1,4}){1,3}$|^(?:[0-9a-fA-F]{1,4}:){1,3}(:[0-9a-fA-F]{1,4}){1,4}$"
            + "^(?:[0-9a-fA-F]{1,4}:){1,2}(:[0-9a-fA-F]{1,4}){1,5}$|^[0-9a-fA-F]{1,4}:(?:(:[0-9a-fA-F]{1,4}){1,6})$|^:(?:(:[0-9a-fA-F]{1,4}){1,7}|:)$");

    /** HTTP 客户端，超时 5 秒。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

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
            String url = API_BASE + ip + "?fields=status,country,countryCode,region,regionName,city,district,lat,lon,timezone,isp,org,as,query,message";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .header("User-Agent", "Mozilla/5.0 (compatible; DrizzlePal IP Bot)")
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ToolExecutionExceptionDomainException("IP 查询服务异常，HTTP 状态码: " + response.statusCode());
            }
            return parseApiResponse(response.body(), ip);
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("IP 归属地查询失败: " + ex.getMessage(), ex);
        }
    }

    private boolean isValidIp(String ip) {
        return IPV4_PATTERN.matcher(ip).matches() || IPV6_PATTERN.matcher(ip).matches();
    }

    private Map<String, Object> parseApiResponse(String body, String requestedIp) {
        // 简单手写 JSON 解析，避免引入额外 JSON 依赖
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ip", requestedIp);

        // 提取 status
        String status = extractJsonString(body, "status");
        result.put("status", status);

        if ("fail".equalsIgnoreCase(status)) {
            String message = extractJsonString(body, "message");
            result.put("message", message);
            result.put("found", false);
            return result;
        }

        result.put("country", extractJsonString(body, "country"));
        result.put("countryCode", extractJsonString(body, "countryCode"));
        result.put("region", extractJsonString(body, "region"));
        result.put("regionName", extractJsonString(body, "regionName"));
        result.put("city", extractJsonString(body, "city"));
        result.put("district", extractJsonString(body, "district"));
        result.put("lat", extractJsonNumber(body, "lat"));
        result.put("lon", extractJsonNumber(body, "lon"));
        result.put("timezone", extractJsonString(body, "timezone"));
        result.put("isp", extractJsonString(body, "isp"));
        result.put("org", extractJsonString(body, "org"));
        result.put("as", extractJsonString(body, "as"));
        result.put("query", extractJsonString(body, "query"));
        result.put("found", true);
        return result;
    }

    private String extractJsonString(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*\"";
        int idx = json.indexOf(pattern);
        if (idx < 0) {
            return null;
        }
        int start = idx + pattern.length();
        int end = json.indexOf('"', start);
        if (end < 0) {
            return null;
        }
        return json.substring(start, end);
    }

    private Double extractJsonNumber(String json, String key) {
        String pattern = "\"" + key + "\"\\s*:\\s*";
        int idx = json.indexOf(pattern);
        if (idx < 0) {
            return null;
        }
        int start = idx + pattern.length();
        int end = start;
        while (end < json.length()
                && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == '-'
                    || json.charAt(end) == 'e' || json.charAt(end) == 'E' || json.charAt(end) == '+')) {
            end++;
        }
        String numStr = json.substring(start, end);
        try {
            return Double.parseDouble(numStr);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
