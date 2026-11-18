package com.drizzlepal.domains.tool.infrastructure.port;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class WeatherToolExecutorAppInfraPortTest {

    private static String loadResource(String name) {
        try (var is = WeatherToolExecutorAppInfraPortTest.class.getClassLoader().getResourceAsStream(name)) {
            if (is == null) {
                throw new IllegalStateException("Resource not found: " + name);
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static final String WTTR_RESPONSE = loadResource("com/drizzlepal/domains/tool/infrastructure/port/wttr-beijing-response.json");

    @Test
    void testExtractJsonArray() {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        String currentCondition = invokeExtractJsonArray(executor, WTTR_RESPONSE, "current_condition");
        System.out.println("=== currentCondition ===");
        System.out.println(currentCondition);
        assertNotNull(currentCondition);
        assertTrue(currentCondition.contains("temp_C"));
    }
    
    @Test
    void testExtractFirstJsonObject() {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        String currentCondition = invokeExtractJsonArray(executor, WTTR_RESPONSE, "current_condition");
        String firstCurrent = invokeExtractFirstJsonObject(executor, currentCondition);
        System.out.println("=== firstCurrent ===");
        System.out.println(firstCurrent);
        assertNotNull(firstCurrent);
        assertTrue(firstCurrent.contains("temp_C"));
    }
    
    @Test
    void testExtractJsonString() {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        String currentCondition = invokeExtractJsonArray(executor, WTTR_RESPONSE, "current_condition");
        String firstCurrent = invokeExtractFirstJsonObject(executor, currentCondition);
        String tempC = invokeExtractJsonString(executor, firstCurrent, "temp_C");
        System.out.println("tempC: '" + tempC + "'");
        assertEquals("3", tempC);
    }
    
    @Test
    void testParseApiResponse() {
        WeatherToolExecutorAppInfraPort executor = new WeatherToolExecutorAppInfraPort();
        
        Map<String, Object> result = invokeParseApiResponse(executor, WTTR_RESPONSE, "北京");
        
        System.out.println("=== parseApiResponse result ===");
        result.forEach((k, v) -> System.out.println(k + " = " + v));
        
        // 验证核心字段
        assertEquals("北京", result.get("city"));
        assertEquals("3°C", result.get("temperature"));
        assertEquals("37°F", result.get("temperatureF"));
        assertEquals("Smoke", result.get("description"));  // 来自 lang_zh
        assertEquals("38%", result.get("humidity"));
        assertEquals("9 km/h NW", result.get("wind"));
        assertEquals("0°C", result.get("feelsLike"));
        assertEquals("0", result.get("uvIndex"));
        assertEquals("3 km", result.get("visibility"));
        assertEquals("1027 hPa", result.get("pressure"));
        assertEquals("3%", result.get("cloudCover"));
        assertEquals("01: 14 PM", result.get("observationTime"));  // 注意：原始数据有空格
        
        // 地区信息
        assertEquals("Beijing", result.get("areaName"));
        assertEquals("China", result.get("country"));
        assertEquals("Beijing", result.get("region"));
        
        // 温度华氏度
        assertEquals("37°F", result.get("temperatureF"));
        
        // 无错误
        assertNull(result.get("error"));
    }
    
    private Map<String, Object> invokeParseApiResponse(WeatherToolExecutorAppInfraPort executor, String body, String city) {
        try {
            java.lang.reflect.Method method = WeatherToolExecutorAppInfraPort.class.getDeclaredMethod("parseApiResponse", String.class, String.class);
            method.setAccessible(true);
            return (Map<String, Object>) method.invoke(executor, body, city);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    
    private String invokeExtractJsonArray(WeatherToolExecutorAppInfraPort executor, String body, String key) {
        try {
            java.lang.reflect.Method method = WeatherToolExecutorAppInfraPort.class.getDeclaredMethod("extractJsonArray", String.class, String.class);
            method.setAccessible(true);
            return (String) method.invoke(executor, body, key);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    
    private String invokeExtractFirstJsonObject(WeatherToolExecutorAppInfraPort executor, String jsonArray) {
        try {
            java.lang.reflect.Method method = WeatherToolExecutorAppInfraPort.class.getDeclaredMethod("extractFirstJsonObject", String.class);
            method.setAccessible(true);
            return (String) method.invoke(executor, jsonArray);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    
    private String invokeExtractJsonString(WeatherToolExecutorAppInfraPort executor, String json, String key) {
        try {
            java.lang.reflect.Method method = WeatherToolExecutorAppInfraPort.class.getDeclaredMethod("extractJsonString", String.class, String.class);
            method.setAccessible(true);
            return (String) method.invoke(executor, json, key);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
