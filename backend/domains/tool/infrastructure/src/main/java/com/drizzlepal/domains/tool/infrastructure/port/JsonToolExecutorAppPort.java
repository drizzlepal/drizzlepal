package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionException;

/** JSON 格式化/压缩/校验工具执行器。 */
@Component
public class JsonToolExecutorAppPort implements ToolExecutorAppPort {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public String code() {
        return "json-format";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParams.action(params, "format");
        String text = ExecutorParams.requireStr(params, "text", "JSON 内容");
        JsonNode node;
        try {
            node = MAPPER.readTree(text);
        } catch (Exception ex) {
            throw new ToolExecutionException("JSON 解析失败: " + ex.getMessage(), ex);
        }
        switch (action) {
            case "format":
            case "pretty":
                try {
                    return Map.of("result", MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node));
                } catch (Exception ex) {
                    throw new ToolExecutionException("JSON 格式化失败", ex);
                }
            case "minify":
                try {
                    return Map.of("result", node.toString());
                } catch (Exception ex) {
                    throw new ToolExecutionException("JSON 压缩失败", ex);
                }
            case "validate":
                return Map.of("valid", true, "type", node.getNodeType().name());
            default:
                throw new ToolExecutionException("不支持的动作: " + action);
        }
    }

}
