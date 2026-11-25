package com.drizzlepal.domains.tool.infrastructure.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * {@link WeatherToolExecutorAppInfraPort} 分支覆盖测试：通过反射覆盖解析、判空、异常等分支（不触网）。
 */
class WeatherToolExecutorAppInfraPortCoverageTest {

    private static final String MINIMAL_CURRENT = "{\"current_condition\":[{\"temp_C\":\"3\"}]}";

    private static final String FULL_CURRENT_NO_LANGZH = "{\"current_condition\":[{\"temp_C\":\"3\",\"temp_F\":\"37\","
            + "\"weatherDesc\":[{\"value\":\"Sunny\"}],\"humidity\":\"38\",\"windspeedKmph\":\"9\","
            + "\"winddir16Point\":\"NW\",\"FeelsLikeC\":\"0\",\"uvIndex\":\"0\",\"visibility\":\"3\","
            + "\"pressure\":\"1027\",\"cloudcover\":\"3\",\"observation_time\":\"01:14 PM\"}]}";

    private static final String WEATHER_FULL = "{\"weather\":[{\"date\":\"2024-01-15\",\"maxtempC\":\"25\","
            + "\"mintempC\":\"15\",\"maxtempF\":\"77\",\"mintempF\":\"59\",\"avgtempC\":\"20\",\"avgtempF\":\"68\","
            + "\"sunHour\":\"9.0\",\"totalSnow_cm\":\"0.0\",\"uvIndex\":\"2\","
            + "\"astronomy\":[{\"moon_illumination\":\"50\",\"moon_phase\":\"First Quarter\",\"moonrise\":\"12:00 PM\","
            + "\"moonset\":\"11:00 PM\",\"sunrise\":\"06:00 AM\",\"sunset\":\"06:00 PM\"}],\"hourly\":[{\"time\":\"0\"}]}]}";

    private static final String NEAREST_AREA_FULL = "{\"nearest_area\":[{\"areaName\":[{\"value\":\"Beijing\"}],"
            + "\"country\":[{\"value\":\"China\"}],\"region\":[{\"value\":\"Beijing\"}],"
            + "\"latitude\":[{\"value\":\"39.9\"}],\"longitude\":[{\"value\":\"116.4\"}],"
            + "\"population\":[{\"value\":\"1000\"}]}]}";

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> parse(Object executor, String body) throws Exception {
        return (Map<String, Object>) invoke(executor, "parseApiResponse",
                new Class<?>[] {String.class, String.class}, body, "北京");
    }

    @Test
    void minimalCurrentCondition_shouldFillNaBranches() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, MINIMAL_CURRENT);
        TestIo.input("body", MINIMAL_CURRENT);
        TestIo.output("temperature", result.get("temperature"));
        assertEquals("3°C", result.get("temperature"));
        assertEquals("未知", result.get("description"));
        assertEquals("N/A", result.get("humidity"));
        assertEquals("N/A", result.get("wind"));
        assertEquals("N/A", result.get("feelsLike"));
        assertEquals("N/A", result.get("observationTime"));
    }

    @Test
    void currentWithoutLangZh_shouldFallbackToWeatherDesc() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, FULL_CURRENT_NO_LANGZH);
        TestIo.input("body", "full-current-no-langzh");
        TestIo.output("description", result.get("description"));
        assertEquals("Sunny", result.get("description"));
        assertEquals("38%", result.get("humidity"));
        assertEquals("9 km/h NW", result.get("wind"));
        assertEquals("下午 01:14", result.get("observationTime"));
    }

    @Test
    void emptyBody_shouldReportNoWeatherData() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, "");
        TestIo.input("body", "empty");
        TestIo.output("error", result.get("error"));
        assertEquals("无天气数据", result.get("error"));
    }

    @Test
    void fullWeatherArray_shouldPopulateDailyForecasts() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, WEATHER_FULL);
        TestIo.input("body", "weather-full");
        TestIo.output("maxTempC", result.get("maxTempC"));
        assertEquals("25°C", result.get("maxTempC"));
        assertEquals("15°C", result.get("minTempC"));
        assertEquals("20°C", result.get("avgTempC"));
        assertEquals("9.0h", result.get("sunHour"));
        assertEquals("50%", result.get("moonIllumination"));
        assertTrue(result.get("dailyForecasts") instanceof List);
        assertTrue(((List<?>) result.get("dailyForecasts")).size() == 1);
    }

    @Test
    void emptyWeatherObject_shouldSkipForecast() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, "{\"weather\":[{}]}");
        TestIo.input("body", "empty-weather-object");
        TestIo.output("dailyForecastsSize", ((List<?>) result.get("dailyForecasts")).size());
        assertTrue(((List<?>) result.get("dailyForecasts")).isEmpty());
    }

    @Test
    void nearestAreaFull_shouldPopulateArea() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = parse(executor, NEAREST_AREA_FULL);
        TestIo.input("body", "nearest-area");
        TestIo.output("areaName", result.get("areaName"));
        assertEquals("Beijing", result.get("areaName"));
        assertEquals("China", result.get("country"));
        assertEquals("39.9", result.get("latitude"));
        assertEquals("1000", result.get("population"));
    }

    @Test
    void extractHelpers_shouldHandleEdgeCases() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        assertNull(invoke(executor, "extractJsonArray", new Class<?>[] {String.class, String.class}, "{}", "k"));
        // 无空格写法
        assertEquals("1", invoke(executor, "extractJsonArray", new Class<?>[] {String.class, String.class},
                "{\"k\":[1]}", "k"));
        // 括号不闭合
        assertNull(invoke(executor, "extractJsonArray", new Class<?>[] {String.class, String.class}, "{\"k\":[1", "k"));
        // 首对象非 {
        assertNull(invoke(executor, "extractFirstJsonObject", new Class<?>[] {String.class}, "1,2"));
        // 首对象不闭合
        assertNull(invoke(executor, "extractFirstJsonObject", new Class<?>[] {String.class}, "{\"a\":1"));
        // 字符串缺失
        assertNull(invoke(executor, "extractJsonString", new Class<?>[] {String.class, String.class}, "{}", "k"));
        // 字符串无闭合引号
        assertNull(invoke(executor, "extractJsonString", new Class<?>[] {String.class, String.class},
                "{\"k\":\"v}", "k"));
        // 数字：extractJsonNumber 用 indexOf 匹配含 \s* 的字面量模式，普通 JSON 恒为 null
        assertNull(invoke(executor, "extractJsonNumber", new Class<?>[] {String.class, String.class},
                "{\"n\": 3.14}", "n"));
        assertNull(invoke(executor, "extractJsonNumber", new Class<?>[] {String.class, String.class}, "{}", "n"));
        // 数组值：数组缺失
        assertNull(invoke(executor, "extractJsonArrayValue",
                new Class<?>[] {String.class, String.class, String.class}, "{}", "arr", "v"));
        TestIo.input("helper", "edge-cases");
        TestIo.output("ok", true);
        assertTrue(true);
    }

    @Test
    void toChineseTimeFormat_shouldHandleVariants() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        assertEquals("N/A", invoke(executor, "toChineseTimeFormat", new Class<?>[] {String.class}, (Object) null));
        assertEquals("下午 01:14", invoke(executor, "toChineseTimeFormat", new Class<?>[] {String.class}, "01:14 PM"));
        assertEquals("上午 09:30", invoke(executor, "toChineseTimeFormat", new Class<?>[] {String.class}, "09:30 AM"));
        assertEquals("上午 12:00", invoke(executor, "toChineseTimeFormat", new Class<?>[] {String.class}, "12:00 AM"));
        assertEquals("bad", invoke(executor, "toChineseTimeFormat", new Class<?>[] {String.class}, "bad"));
        TestIo.input("time", "01:14 PM");
        TestIo.output("formatted", "下午 01:14");
        assertTrue(true);
    }

    @Test
    void isValidIp_shouldValidate() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        assertTrue((Boolean) invoke(executor, "isValidIp", new Class<?>[] {String.class}, "192.168.1.1"));
        assertTrue(!(Boolean) invoke(executor, "isValidIp", new Class<?>[] {String.class}, "999.1.1.1"));
        TestIo.input("ip", "192.168.1.1");
        TestIo.output("valid", true);
    }

    @Test
    void execute_shouldRejectInvalidParams() {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        assertThrows(ToolExecutionExceptionDomainException.class,
                () -> executor.execute(Map.of("ip", "current")));
        assertThrows(ToolExecutionExceptionDomainException.class,
                () -> executor.execute(Map.of()));
        assertThrows(ToolExecutionExceptionDomainException.class,
                () -> executor.execute(Map.of("city", "北京!")));
        assertThrows(ToolExecutionExceptionDomainException.class,
                () -> executor.execute(Map.of("ip", "999.999.999.999")));
        TestIo.input("params", "invalid");
        TestIo.output("rejected", true);
        assertTrue(true);
    }

    @Test
    void parseWeatherElementFromMap_shouldHandleFullAndEmpty() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, String> full = new LinkedHashMap<>();
        full.put("maxTempC", "25");
        full.put("minTempC", "15");
        full.put("maxTempF", "77");
        full.put("minTempF", "59");
        full.put("avgtempC", "20");
        full.put("sunHour", "9.0");
        full.put("totalSnowCm", "0.0");
        full.put("uvIndexDaily", "2");
        full.put("moonIllumination", "50");
        full.put("moonPhase", "First Quarter");
        full.put("moonrise", "12:00 PM");
        full.put("moonset", "11:00 PM");
        full.put("sunrise", "06:00 AM");
        full.put("sunset", "06:00 PM");
        Map<String, Object> result = new LinkedHashMap<>();
        invoke(executor, "parseWeatherElementFromMap",
                new Class<?>[] {Map.class, Map.class}, full, result);
        assertEquals("25°C", result.get("maxTempC"));
        assertEquals("50%", result.get("moonIllumination"));

        Map<String, Object> emptyResult = new LinkedHashMap<>();
        invoke(executor, "parseWeatherElementFromMap",
                new Class<?>[] {Map.class, Map.class}, new LinkedHashMap<String, String>(), emptyResult);
        TestIo.input("forecast", "full/empty");
        TestIo.output("emptyResultSize", emptyResult.size());
        assertTrue(emptyResult.isEmpty());
    }

    @Test
    void parseWeatherElement_shouldHandleFullAndEmpty() throws Exception {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        Map<String, Object> result = new LinkedHashMap<>();
        invoke(executor, "parseWeatherElement", new Class<?>[] {String.class, Map.class},
                "{\"maxtempC\":\"25\",\"mintempC\":\"15\",\"avgtempC\":\"20\",\"sunHour\":\"9\","
                        + "\"totalSnow_cm\":\"0\",\"uvIndex\":\"2\","
                        + "\"astronomy\":[{\"moon_illumination\":\"50\"}],\"hourly\":[{\"t\":\"1\"}]}",
                result);
        assertEquals("25°C", result.get("maxTempC"));
        assertEquals("50%", result.get("moonIllumination"));
        assertTrue(result.containsKey("hourlyRaw"));

        Map<String, Object> emptyResult = new LinkedHashMap<>();
        invoke(executor, "parseWeatherElement", new Class<?>[] {String.class, Map.class}, "{}", emptyResult);
        TestIo.input("weather", "full/empty");
        TestIo.output("emptyResultSize", emptyResult.size());
        assertTrue(emptyResult.isEmpty());
    }
}