package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** JSON 格式化/压缩/校验工具执行器。 */
@Component
public class JsonToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** JSON 对象映射器，已开启缩进输出。 */
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public String code() {
        return "json-format";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "format");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "JSON 内容");
        JsonNode node;
        try {
            node = MAPPER.readTree(text);
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("JSON 解析失败: " + ex.getMessage(), ex);
        }
        switch (action) {
            case "format" :
            case "pretty" :
                try {
                    return Map.of("result", MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node));
                } catch (Exception ex) {
                    throw new ToolExecutionExceptionDomainException("JSON 格式化失败", ex);
                }
            case "minify" :
                try {
                    return Map.of("result", node.toString());
                } catch (Exception ex) {
                    throw new ToolExecutionExceptionDomainException("JSON 压缩失败", ex);
                }
            case "validate" :
                return Map.of("valid", true, "type", node.getNodeType().name());
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

}
