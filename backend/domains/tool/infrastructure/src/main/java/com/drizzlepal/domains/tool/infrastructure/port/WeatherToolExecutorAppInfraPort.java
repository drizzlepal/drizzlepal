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
 * 天气查询工具执行器。
 *
 * <p>支持两种查询方式：</p>
 * <ul>
 *   <li>查询指定城市：传入 {@code city} 参数，返回该城市的天气信息。</li>
 *   <li>查询当前 IP 所在城市：不传 {@code city} 参数，由 Controller 解析客户端 IP 后传入 city。</li>
 * </ul>
 *
 * <p>底层调用免费天气服务 {@code https://wttr.in} 获取天气信息，无需 API Key。</p>
 */
@Component
public class WeatherToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** 工具标识编码。 */
    private static final String CODE = "weather";

    /** 天气服务基础地址（wttr.in 提供免费天气 API，无需 Key）。 */
    private static final String API_BASE = "http://wttr.in/";

    /** 城市名正则：中文、英文、空格、连字符。 */
    private static final Pattern CITY_PATTERN = Pattern.compile("^[\\p{L}\\s\\-]{1,64}$");

    /** HTTP 客户端，超时 8 秒。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String city = ExecutorParamsDomainInfraPort.str(params, "city");
        if (city == null || city.isBlank()) {
            throw new ToolExecutionExceptionDomainException("请提供城市参数（city），例如 {\"city\": \"北京\"}");
        }
        city = city.trim();
        if (!CITY_PATTERN.matcher(city).matches()) {
            throw new ToolExecutionExceptionDomainException("无效的城市名称: " + city);
        }

        try {
            // wttr.in 格式：https://wttr.in/城市?format=j1 返回 JSON
            String url = API_BASE + city + "?format=j1&lang=zh";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .header("Accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0 (compatible; DrizzlePal Weather Bot)")
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ToolExecutionExceptionDomainException("天气服务异常，HTTP 状态码: " + response.statusCode());
            }
            return parseApiResponse(response.body(), city);
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("天气查询失败: " + ex.getMessage(), ex);
        }
    }

    private Map<String, Object> parseApiResponse(String body, String requestedCity) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", requestedCity);

        // 解析 wttr.in 返回的 JSON 结构
        // 示例结构：
        // {
        //   "current_condition": [{ "temp_C": "25", "weatherDesc": [{ "value": "Sunny" }], ... }],
        //   "nearest_area": [{ "areaName": [{ "value": "Beijing" }], "country": [...], "region": [...] }],
        //   "weather": [{ "date": "2024-01-15", "avgtempC": "20", ... }]
        // }

        try {
            // 简单的 JSON 解析（避免引入额外依赖）
            String currentCondition = extractJsonArray(body, "current_condition");
            if (currentCondition == null || currentCondition.isBlank()) {
                result.put("error", "无天气数据");
                return result;
            }

            // 取第一个 current_condition 对象
            String firstCurrent = extractFirstJsonObject(currentCondition);
            if (firstCurrent == null) {
                result.put("error", "解析天气数据失败");
                return result;
            }

            String tempC = extractJsonString(firstCurrent, "temp_C");
            String tempF = extractJsonString(firstCurrent, "temp_F");
            // wttr.in 返回的中文描述在 lang_zh 数组中
            String weatherDesc = extractJsonArrayValue(firstCurrent, "lang_zh", "value");
            if (weatherDesc == null || weatherDesc.isBlank()) {
                // 备选：使用 weatherDesc (英文)
                weatherDesc = extractJsonArrayValue(firstCurrent, "weatherDesc", "value");
            }
            String humidity = extractJsonString(firstCurrent, "humidity");
            String windKmph = extractJsonString(firstCurrent, "windspeedKmph");
            String windDir = extractJsonString(firstCurrent, "winddir16Point");
            String feelsLikeC = extractJsonString(firstCurrent, "FeelsLikeC");
            String uvIndex = extractJsonString(firstCurrent, "uvIndex");
            String visibility = extractJsonString(firstCurrent, "visibility");
            String pressure = extractJsonString(firstCurrent, "pressure");
            String cloudCover = extractJsonString(firstCurrent, "cloudcover");
            String localObsTime = extractJsonString(firstCurrent, "observation_time");

            result.put("temperature", tempC != null ? tempC + "°C" : "N/A");
            result.put("temperatureF", tempF != null ? tempF + "°F" : "N/A");
            result.put("description", weatherDesc != null ? weatherDesc : "未知");
            result.put("humidity", humidity != null ? humidity + "%" : "N/A");
            result.put("wind", windKmph != null ? windKmph + " km/h " + (windDir != null ? windDir : "") : "N/A");
            result.put("feelsLike", feelsLikeC != null ? feelsLikeC + "°C" : "N/A");
            result.put("uvIndex", uvIndex != null ? uvIndex : "N/A");
            result.put("visibility", visibility != null ? visibility + " km" : "N/A");
            result.put("pressure", pressure != null ? pressure + " hPa" : "N/A");
            result.put("cloudCover", cloudCover != null ? cloudCover + "%" : "N/A");
            result.put("observationTime", localObsTime != null ? localObsTime : "N/A");

            // 解析地区信息
            String nearestArea = extractJsonArray(body, "nearest_area");
            if (nearestArea != null) {
                String firstArea = extractFirstJsonObject(nearestArea);
                if (firstArea != null) {
                    String areaName = extractJsonArrayValue(firstArea, "areaName", "value");
                    String country = extractJsonArrayValue(firstArea, "country", "value");
                    String region = extractJsonArrayValue(firstArea, "region", "value");
                    result.put("areaName", areaName);
                    result.put("country", country);
                    result.put("region", region);
                }
            }

            return result;
        } catch (Exception ex) {
            result.put("error", "解析天气数据失败: " + ex.getMessage());
            return result;
        }
    }

    // 以下是简单的 JSON 解析工具方法

    private String extractJsonArray(String json, String key) {
        // 简单字面量匹配：找到 "key": [ 的位置
        String pattern = "\"" + key + "\": [";
        int idx = json.indexOf(pattern);
        if (idx < 0) {
            // 兼容无空格的情况: "key":[
            pattern = "\"" + key + "\":[";
            idx = json.indexOf(pattern);
            if (idx < 0) {
                return null;
            }
        }
        int start = idx + pattern.length();
        int bracketCount = 1;
        int end = start;
        while (end < json.length() && bracketCount > 0) {
            char c = json.charAt(end);
            if (c == '[') {
                bracketCount++;
            } else if (c == ']') {
                bracketCount--;
            }
            end++;
        }
        if (bracketCount != 0) {
            return null;
        }
        return json.substring(start, end - 1);
    }

    private String extractFirstJsonObject(String jsonArray) {
        jsonArray = jsonArray.trim();
        if (!jsonArray.startsWith("{")) {
            return null;
        }
        int bracketCount = 1;
        int end = 1;
        while (end < jsonArray.length() && bracketCount > 0) {
            char c = jsonArray.charAt(end);
            if (c == '{') {
                bracketCount++;
            } else if (c == '}') {
                bracketCount--;
            }
            end++;
        }
        if (bracketCount != 0) {
            return null;
        }
        return jsonArray.substring(0, end);
    }

    private String extractJsonString(String json, String key) {
        // 简单字面量匹配：找到 "key": " 的位置
        String pattern = "\"" + key + "\": \"";
        int idx = json.indexOf(pattern);
        if (idx < 0) {
            // 兼容无空格的情况: "key":"
            pattern = "\"" + key + "\":\"";
            idx = json.indexOf(pattern);
            if (idx < 0) {
                return null;
            }
        }
        int start = idx + pattern.length();
        int end = json.indexOf('"', start);
        if (end < 0) {
            return null;
        }
        return json.substring(start, end);
    }

    private String extractJsonNumber(String json, String key) {
        String pattern = "\\\"" + key + "\\\"" + "\\s*:\\s*";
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
        return json.substring(start, end);
    }

    private String extractJsonArrayValue(String jsonObject, String arrayKey, String valueKey) {
        String array = extractJsonArray(jsonObject, arrayKey);
        if (array == null) {
            return null;
        }
        String firstObj = extractFirstJsonObject(array);
        if (firstObj == null) {
            return null;
        }
        return extractJsonString(firstObj, valueKey);
    }
}
