package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

/**
 * 天气查询工具执行器。
 *
 * <p>支持两种查询方式：</p>
 * <ul>
 *   <li>查询指定城市：传入 {@code city} 参数，返回该城市的天气信息。</li>
 *   <li>查询当前 IP 所在城市：传入 {@code ip: "current"} 或不传 {@code city}，由 Controller 解析客户端 IP 后自动查询归属地城市并获取天气。</li>
 * </ul>
 *
 * <p>底层调用免费天气服务 {@code https://wttr.in} 获取天气信息，无需 API Key。IP 归属地调用 {@code https://ip-api.com}。</p>
 */
@Component
public class WeatherToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** 工具标识编码。 */
    private static final String CODE = "weather";

    /** 天气服务基础地址（wttr.in 提供免费天气 API，无需 Key）。 */
    private static final String WEATHER_API_BASE = "http://wttr.in/";

    /** IP 归属地查询 API 基础地址。 */
    private static final String IP_API_BASE = "https://ip-api.com/json/";

    /** 城市名正则：中文、英文、空格、连字符。 */
    private static final Pattern CITY_PATTERN = Pattern.compile("^[\\p{L}\\s\\-]{1,64}$");

    /** IPv4 地址正则模式。 */
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");

    /** HTTP 客户端，超时 8 秒。 */
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    /** 天气数据缓存（每城市 30 分钟 TTL）。 */
    private Cache weatherCache;

    /** 缓存管理器（由 Spring 注入）。 */
    @Resource
    private CacheManager cacheManager;

    @PostConstruct
    void initCache() {
        // 获取 weather 缓存区域（已在 CacheAutoConfiguration 中按配置创建，30 分钟 TTL、LRU）
        this.weatherCache = cacheManager.getCache("weather");
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String city = ExecutorParamsDomainInfraPort.str(params, "city");
        String ip = ExecutorParamsDomainInfraPort.str(params, "ip");

        // 如果没传 city 但传了 ip=current/self，则需要先解析 IP 归属地获取城市
        boolean needResolveIp = (city == null || city.isBlank()) && ip != null && ("current".equalsIgnoreCase(ip) || "self".equalsIgnoreCase(ip));

        if (needResolveIp) {
            throw new ToolExecutionExceptionDomainException("请提供 IP 地址参数（ip），或由 Controller 在请求头解析后传入 city");
        }

        // 如果既没 city 也没 ip，报错
        if ((city == null || city.isBlank()) && (ip == null || ip.isBlank())) {
            throw new ToolExecutionExceptionDomainException("请提供城市参数（city）或 IP 参数（ip），例如 {\"city\": \"北京\"} 或 {\"ip\": \"current\"}");
        }

        // 如果有 city，直接查天气
        if (city != null && !city.isBlank()) {
            city = city.trim();
            if (!CITY_PATTERN.matcher(city).matches()) {
                throw new ToolExecutionExceptionDomainException("无效的城市名称: " + city);
            }
            return queryWeatherWithCache(city);
        }

        // 如果有具体 IP，先解析归属地再查天气
        if (ip != null && !ip.isBlank()) {
            ip = ip.trim();
            if (!isValidIp(ip)) {
                throw new ToolExecutionExceptionDomainException("无效的 IP 地址: " + ip);
            }
            String resolvedCity = resolveCityFromIp(ip);
            if (resolvedCity == null) {
                throw new ToolExecutionExceptionDomainException("无法从 IP 解析城市: " + ip);
            }
            return queryWeatherWithCache(resolvedCity);
        }

        throw new ToolExecutionExceptionDomainException("请提供城市参数（city）或 IP 参数（ip）");
    }

    /**
     * 根据 IP 解析城市名（调用 ip-api.com）。
     */
    private String resolveCityFromIp(String ip) {
        try {
            String url = IP_API_BASE + ip + "?fields=status,city,regionName,country,query,message";
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .header("Accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0 (compatible; DrizzlePal Weather Bot)")
                    .build();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            String body = response.body();
            String status = extractJsonString(body, "status");
            if (!"success".equalsIgnoreCase(status)) {
                return null;
            }
            // 优先用 city，没有则用 regionName
            String city = extractJsonString(body, "city");
            if (city == null || city.isBlank()) {
                city = extractJsonString(body, "regionName");
            }
            return city;
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 查询指定城市的天气。
     */
    private Map<String, Object> queryWeather(String city) {
        try {
            // wttr.in 格式：https://wttr.in/城市?format=j1 返回 JSON
            String url = WEATHER_API_BASE + city + "?format=j1&lang=zh";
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

    /**
     * 带缓存的天气查询：每城市缓存 30 分钟。
     */
    private Map<String, Object> queryWeatherWithCache(String city) {
        if (weatherCache == null) {
            // 缓存未初始化（极少见），直接查询
            return queryWeather(city);
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> cached = weatherCache.get(city, Map.class, () -> queryWeather(city))
                    .orElseGet(() -> queryWeather(city));
            // 标记是否来自缓存，便于前端展示
            cached.put("cached", true);
            return cached;
        } catch (Exception ex) {
            // 缓存异常时回源查询
            return queryWeather(city);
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
        //   "weather": [{ "date": "2024-01-15", "avgtempC": "20", "maxtempC": "25", "mintempC": "15",
        //     "astronomy": [...], "hourly": [...], "sunHour": "9.0", "totalSnow_cm": "0.0", "uvIndex": "2" }]
        // }

        try {
            // 解析当前天气状况
            parseCurrentCondition(body, result);

            // 解析今日天气详情（最高/最低温、天文、逐小时）
            parseWeatherDetails(body, result);

            // 解析地区信息
            parseNearestArea(body, result);

            return result;
        } catch (Exception ex) {
            result.put("error", "解析天气数据失败: " + ex.getMessage());
            return result;
        }
    }

    private void parseCurrentCondition(String body, Map<String, Object> result) {
        String currentCondition = extractJsonArray(body, "current_condition");
        if (currentCondition == null || currentCondition.isBlank()) {
            result.put("error", "无天气数据");
            return;
        }

        // 取第一个 current_condition 对象
        String firstCurrent = extractFirstJsonObject(currentCondition);
        if (firstCurrent == null) {
            result.put("error", "解析天气数据失败");
            return;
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
        String windDirDegree = extractJsonString(firstCurrent, "winddirDegree");
        String feelsLikeC = extractJsonString(firstCurrent, "FeelsLikeC");
        String feelsLikeF = extractJsonString(firstCurrent, "FeelsLikeF");
        String uvIndex = extractJsonString(firstCurrent, "uvIndex");
        String visibility = extractJsonString(firstCurrent, "visibility");
        String visibilityMiles = extractJsonString(firstCurrent, "visibilityMiles");
        String pressure = extractJsonString(firstCurrent, "pressure");
        String pressureInches = extractJsonString(firstCurrent, "pressureInches");
        String cloudCover = extractJsonString(firstCurrent, "cloudcover");
        String localObsTime = extractJsonString(firstCurrent, "observation_time");
        String precipMM = extractJsonString(firstCurrent, "precipMM");
        String precipInches = extractJsonString(firstCurrent, "precipInches");
        String weatherCode = extractJsonString(firstCurrent, "weatherCode");
        String dewPointC = extractJsonString(firstCurrent, "DewPointC");
        String dewPointF = extractJsonString(firstCurrent, "DewPointF");
        String heatIndexC = extractJsonString(firstCurrent, "HeatIndexC");
        String heatIndexF = extractJsonString(firstCurrent, "HeatIndexF");
        String windChillC = extractJsonString(firstCurrent, "WindChillC");
        String windChillF = extractJsonString(firstCurrent, "WindChillF");
        String windGustKmph = extractJsonString(firstCurrent, "WindGustKmph");
        String windGustMiles = extractJsonString(firstCurrent, "WindGustMiles");

        // 转换观测时间为中文格式
        String observationTime = toChineseTimeFormat(localObsTime);

        result.put("temperature", tempC != null ? tempC + "°C" : "N/A");
        result.put("temperatureF", tempF != null ? tempF + "°F" : "N/A");
        result.put("description", weatherDesc != null ? weatherDesc : "未知");
        result.put("humidity", humidity != null ? humidity + "%" : "N/A");
        result.put("wind", windKmph != null ? windKmph + " km/h " + (windDir != null ? windDir : "") : "N/A");
        result.put("windDirDegree", windDirDegree);
        result.put("feelsLike", feelsLikeC != null ? feelsLikeC + "°C" : "N/A");
        result.put("feelsLikeF", feelsLikeF != null ? feelsLikeF + "°F" : "N/A");
        result.put("uvIndex", uvIndex != null ? uvIndex : "N/A");
        result.put("visibility", visibility != null ? visibility + " km" : "N/A");
        result.put("visibilityMiles", visibilityMiles != null ? visibilityMiles + " miles" : "N/A");
        result.put("pressure", pressure != null ? pressure + " hPa" : "N/A");
        result.put("pressureInches", pressureInches != null ? pressureInches + " inHg" : "N/A");
        result.put("cloudCover", cloudCover != null ? cloudCover + "%" : "N/A");
        result.put("observationTime", observationTime);
        result.put("precipMM", precipMM != null ? precipMM + " mm" : "N/A");
        result.put("precipInches", precipInches != null ? precipInches + " in" : "N/A");
        result.put("weatherCode", weatherCode);
        result.put("dewPointC", dewPointC != null ? dewPointC + "°C" : "N/A");
        result.put("dewPointF", dewPointF != null ? dewPointF + "°F" : "N/A");
        result.put("heatIndexC", heatIndexC != null ? heatIndexC + "°C" : "N/A");
        result.put("heatIndexF", heatIndexF != null ? heatIndexF + "°F" : "N/A");
        result.put("windChillC", windChillC != null ? windChillC + "°C" : "N/A");
        result.put("windChillF", windChillF != null ? windChillF + "°F" : "N/A");
        result.put("windGustKmph", windGustKmph != null ? windGustKmph + " km/h" : "N/A");
        result.put("windGustMiles", windGustMiles != null ? windGustMiles + " mph" : "N/A");
    }

    private void parseWeatherDetails(String body, Map<String, Object> result) {
        // 解析未来 3 天天气详情（从 weather 数组）
        String weatherArray = extractJsonArray(body, "weather");
        if (weatherArray != null) {
            // 解析所有天气元素（通常 3 天）
            List<Map<String, String>> dailyForecasts = parseAllWeatherElements(weatherArray);
            if (!dailyForecasts.isEmpty()) {
                // 第一天作为当前天气的最高/最低温
                Map<String, String> first = dailyForecasts.get(0);
                parseWeatherElementFromMap(first, result);
            }
            // 存储未来 3 天预报数组供前端使用
            result.put("dailyForecasts", dailyForecasts);
        }
    }

    /**
     * 解析 weather 数组中的所有天气元素（未来 3 天）。
     */
    private List<Map<String, String>> parseAllWeatherElements(String weatherArray) {
        List<Map<String, String>> forecasts = new ArrayList<>();
        String remaining = weatherArray.trim();
        // 简单按对象分割解析
        int braceCount = 0;
        int start = -1;
        for (int i = 0; i < remaining.length(); i++) {
            char c = remaining.charAt(i);
            if (c == '{') {
                if (braceCount == 0) {
                    start = i;
                }
                braceCount++;
            } else if (c == '}') {
                braceCount--;
                if (braceCount == 0 && start >= 0) {
                    String obj = remaining.substring(start, i + 1);
                    Map<String, String> forecast = parseWeatherElementToMap(obj);
                    if (!forecast.isEmpty()) {
                        forecasts.add(forecast);
                    }
                    start = -1;
                }
            }
        }
        return forecasts;
    }

    /**
     * 解析单个天气对象为 Map。
     */
    private Map<String, String> parseWeatherElementToMap(String weatherObj) {
        Map<String, String> forecast = new LinkedHashMap<>();
        String date = extractJsonString(weatherObj, "date");
        String maxTempC = extractJsonString(weatherObj, "maxtempC");
        String minTempC = extractJsonString(weatherObj, "mintempC");
        String maxTempF = extractJsonString(weatherObj, "maxtempF");
        String minTempF = extractJsonString(weatherObj, "mintempF");
        String avgtempC = extractJsonString(weatherObj, "avgtempC");
        String avgtempF = extractJsonString(weatherObj, "avgtempF");
        String sunHour = extractJsonString(weatherObj, "sunHour");
        String totalSnowCm = extractJsonString(weatherObj, "totalSnow_cm");
        String uvIndexDaily = extractJsonString(weatherObj, "uvIndex");

        // 解析 astronomy (天文数据)
        String astronomyArray = extractJsonArray(weatherObj, "astronomy");
        String moonIllumination = null, moonPhase = null, moonrise = null, moonset = null, sunrise = null, sunset = null;
        if (astronomyArray != null) {
            String firstAstronomy = extractFirstJsonObject(astronomyArray);
            if (firstAstronomy != null) {
                moonIllumination = extractJsonString(firstAstronomy, "moon_illumination");
                moonPhase = extractJsonString(firstAstronomy, "moon_phase");
                moonrise = extractJsonString(firstAstronomy, "moonrise");
                moonset = extractJsonString(firstAstronomy, "moonset");
                sunrise = extractJsonString(firstAstronomy, "sunrise");
                sunset = extractJsonString(firstAstronomy, "sunset");
            }
        }

        // 解析 hourly (逐小时预报)
        String hourlyArray = extractJsonArray(weatherObj, "hourly");
        String hourlyRaw = hourlyArray != null ? hourlyArray : null;

        if (date != null) {
            forecast.put("date", date);
        }
        if (maxTempC != null) {
            forecast.put("maxTempC", maxTempC);
        }
        if (minTempC != null) {
            forecast.put("minTempC", minTempC);
        }
        if (maxTempF != null) {
            forecast.put("maxTempF", maxTempF);
        }
        if (minTempF != null) {
            forecast.put("minTempF", minTempF);
        }
        if (avgtempC != null) {
            forecast.put("avgtempC", avgtempC);
        }
        if (avgtempF != null) {
            forecast.put("avgtempF", avgtempF);
        }
        if (sunHour != null) {
            forecast.put("sunHour", sunHour);
        }
        if (totalSnowCm != null) {
            forecast.put("totalSnowCm", totalSnowCm);
        }
        if (uvIndexDaily != null) {
            forecast.put("uvIndexDaily", uvIndexDaily);
        }
        if (moonIllumination != null) {
            forecast.put("moonIllumination", moonIllumination);
        }
        if (moonPhase != null) {
            forecast.put("moonPhase", moonPhase);
        }
        if (moonrise != null) {
            forecast.put("moonrise", moonrise);
        }
        if (moonset != null) {
            forecast.put("moonset", moonset);
        }
        if (sunrise != null) {
            forecast.put("sunrise", sunrise);
        }
        if (sunset != null) {
            forecast.put("sunset", sunset);
        }
        if (hourlyRaw != null) {
            forecast.put("hourlyRaw", hourlyRaw);
        }

        return forecast;
    }

    /**
     * 将解析好的每日预报 Map 转换为结果格式。
     */
    private void parseWeatherElementFromMap(Map<String, String> forecast, Map<String, Object> result) {
        String maxTempC = forecast.get("maxTempC");
        String minTempC = forecast.get("minTempC");
        String maxTempF = forecast.get("maxTempF");
        String minTempF = forecast.get("minTempF");
        String sunHour = forecast.get("sunHour");
        String uvIndexDaily = forecast.get("uvIndexDaily");

        if (maxTempC != null && minTempC != null) {
            result.put("maxTempC", maxTempC + "°C");
            result.put("minTempC", minTempC + "°C");
            result.put("maxTempF", maxTempF != null ? maxTempF + "°F" : "N/A");
            result.put("minTempF", minTempF != null ? minTempF + "°F" : "N/A");
        }
        if (forecast.get("avgtempC") != null) {
            result.put("avgTempC", forecast.get("avgtempC") + "°C");
            result.put("avgTempF", forecast.get("avgtempF") != null ? forecast.get("avgtempF") + "°F" : "N/A");
        }
        if (sunHour != null) {
            result.put("sunHour", sunHour + "h");
        }
        if (forecast.get("totalSnowCm") != null) {
            result.put("totalSnowCm", forecast.get("totalSnowCm") + " cm");
        }
        if (uvIndexDaily != null) {
            result.put("uvIndexDaily", uvIndexDaily);
        }

        // astronomy 数据直接透传
        String moonIllumination = forecast.get("moonIllumination");
        String moonPhase = forecast.get("moonPhase");
        String moonrise = forecast.get("moonrise");
        String moonset = forecast.get("moonset");
        String sunrise = forecast.get("sunrise");
        String sunset = forecast.get("sunset");

        if (moonIllumination != null) {
            result.put("moonIllumination", moonIllumination + "%");
        }
        if (moonPhase != null) {
            result.put("moonPhase", moonPhase);
        }
        if (moonrise != null) {
            result.put("moonrise", moonrise);
        }
        if (moonset != null) {
            result.put("moonset", moonset);
        }
        if (sunrise != null) {
            result.put("sunrise", sunrise);
        }
        if (sunset != null) {
            result.put("sunset", sunset);
        }
    }

    private void parseWeatherElement(String firstWeather, Map<String, Object> result) {
        String maxTempC = extractJsonString(firstWeather, "maxtempC");
        String minTempC = extractJsonString(firstWeather, "mintempC");
        String maxTempF = extractJsonString(firstWeather, "maxtempF");
        String minTempF = extractJsonString(firstWeather, "mintempF");
        String avgtempC = extractJsonString(firstWeather, "avgtempC");
        String avgtempF = extractJsonString(firstWeather, "avgtempF");
        String sunHour = extractJsonString(firstWeather, "sunHour");
        String totalSnowCm = extractJsonString(firstWeather, "totalSnow_cm");
        String uvIndexDaily = extractJsonString(firstWeather, "uvIndex");

        if (maxTempC != null && minTempC != null) {
            result.put("maxTempC", maxTempC + "°C");
            result.put("minTempC", minTempC + "°C");
            result.put("maxTempF", maxTempF != null ? maxTempF + "°F" : "N/A");
            result.put("minTempF", minTempF != null ? minTempF + "°F" : "N/A");
        }
        if (avgtempC != null) {
            result.put("avgTempC", avgtempC + "°C");
            result.put("avgTempF", avgtempF != null ? avgtempF + "°F" : "N/A");
        }
        if (sunHour != null) {
            result.put("sunHour", sunHour + "h");
        }
        if (totalSnowCm != null) {
            result.put("totalSnowCm", totalSnowCm + " cm");
        }
        if (uvIndexDaily != null) {
            result.put("uvIndexDaily", uvIndexDaily);
        }

        // 解析 astronomy (天文数据)
        String astronomyArray = extractJsonArray(firstWeather, "astronomy");
        if (astronomyArray != null) {
            String firstAstronomy = extractFirstJsonObject(astronomyArray);
            if (firstAstronomy != null) {
                String moonIllumination = extractJsonString(firstAstronomy, "moon_illumination");
                String moonPhase = extractJsonString(firstAstronomy, "moon_phase");
                String moonrise = extractJsonString(firstAstronomy, "moonrise");
                String moonset = extractJsonString(firstAstronomy, "moonset");
                String sunrise = extractJsonString(firstAstronomy, "sunrise");
                String sunset = extractJsonString(firstAstronomy, "sunset");

                if (moonIllumination != null) {
                    result.put("moonIllumination", moonIllumination + "%");
                }
                if (moonPhase != null) {
                    result.put("moonPhase", moonPhase);
                }
                if (moonrise != null) {
                    result.put("moonrise", moonrise);
                }
                if (moonset != null) {
                    result.put("moonset", moonset);
                }
                if (sunrise != null) {
                    result.put("sunrise", sunrise);
                }
                if (sunset != null) {
                    result.put("sunset", sunset);
                }
            }
        }

        // 解析 hourly (逐小时预报)
        String hourlyArray = extractJsonArray(firstWeather, "hourly");
        if (hourlyArray != null) {
            // 返回原始 hourly 数组字符串，前端自行解析
            result.put("hourlyRaw", hourlyArray);
        }
    }

    private void parseNearestArea(String body, Map<String, Object> result) {
        // 解析地区信息
        String nearestArea = extractJsonArray(body, "nearest_area");
        if (nearestArea != null) {
            String firstArea = extractFirstJsonObject(nearestArea);
            if (firstArea != null) {
                String areaName = extractJsonArrayValue(firstArea, "areaName", "value");
                String country = extractJsonArrayValue(firstArea, "country", "value");
                String region = extractJsonArrayValue(firstArea, "region", "value");
                String latitude = extractJsonArrayValue(firstArea, "latitude", "value");
                String longitude = extractJsonArrayValue(firstArea, "longitude", "value");
                String population = extractJsonArrayValue(firstArea, "population", "value");

                result.put("areaName", areaName);
                result.put("country", country);
                result.put("region", region);
                if (latitude != null) {
                    result.put("latitude", latitude);
                }
                if (longitude != null) {
                    result.put("longitude", longitude);
                }
                if (population != null) {
                    result.put("population", population);
                }
            }
        }
    }

    private boolean isValidIp(String ip) {
        return IPV4_PATTERN.matcher(ip).matches();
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
        int end = json.indexOf('\"', start);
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

    /**
     * 将 wttr.in 返回的观测时间转为中文格式。
     * 输入示例："01: 14 PM" 或 "01:14 PM"
     * 输出示例："下午 01:14" 或 "上午 09:30"
     */
    private String toChineseTimeFormat(String time) {
        if (time == null || time.isBlank()) {
            return "N/A";
        }
        try {
            String clean = time.trim().replace(" ", "");
            // 解析 12 小时制，如 "01:14PM"
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("hh:mma", java.util.Locale.ENGLISH);
            java.time.LocalTime localTime = java.time.LocalTime.parse(clean, formatter);
            int hour = localTime.getHour();
            int minute = localTime.getMinute();
            String ampm = hour >= 12 ? "下午" : "上午";
            int displayHour = hour == 0 || hour == 12 ? 12 : hour % 12;
            return String.format("%s %02d:%02d", ampm, displayHour, minute);
        } catch (Exception ex) {
            // 解析失败返回原始值
            return time;
        }
    }
}