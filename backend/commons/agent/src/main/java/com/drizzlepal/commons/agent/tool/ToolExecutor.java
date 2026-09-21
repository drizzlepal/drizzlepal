package com.drizzlepal.commons.agent.tool;

import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 工具执行器。
 *
 * <p>
 * 负责反序列化工具参数并调用工具实例，将异常转换为错误结果字符串。
 * </p>
 */
public class ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolExecutor.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ToolRegistry registry;
    private final ObjectMapper objectMapper;

    /**
     * 构造工具执行器。
     *
     * @param registry
     *        工具注册中心
     * @param objectMapper
     *        JSON 序列化器
     */
    public ToolExecutor(ToolRegistry registry, ObjectMapper objectMapper) {
        this.registry = registry;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行工具调用。
     *
     * @param name
     *        工具名称
     * @param argumentsJson
     *        参数 JSON 字符串
     * @return 执行结果
     */
    public String execute(String name, String argumentsJson) {
        Tool tool = registry.get(name);
        if (tool == null) {
            log.warn("工具未注册: {}", name);
            return "{\"error\":\"tool not found: " + name + "\"}";
        }

        try {
            Map<String, Object> args;
            if (argumentsJson != null && !argumentsJson.isEmpty() && !"{}".equals(argumentsJson)) {
                args = objectMapper.readValue(argumentsJson, MAP_TYPE);
            } else {
                args = Map.of();
            }

            String result = tool.execute(args);
            log.debug("工具执行完成 name={} result_length={}", name, result != null ? result.length() : 0);
            return result;
        } catch (Exception e) {
            log.error("工具执行异常 name={}", name, e);
            return "{\"error\":\"" + e.getClass().getSimpleName() + ": " + e.getMessage() + "\"}";
        }
    }
}
