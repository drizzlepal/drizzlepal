package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** Unicode 转义编解码工具执行器。 */
@Component
public class UnicodeToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "unicode-escape";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "encode");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        switch (action) {
            case "encode" :
                return Map.of("result", encode(text));
            case "decode" :
                return Map.of("result", decode(text));
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

    private String encode(String text) {
        StringBuilder builder = new StringBuilder(text.length() * 2);
        for (char c : text.toCharArray()) {
            builder.append(String.format("\\u%04x", (int) c));
        }
        return builder.toString();
    }

    private String decode(String text) {
        StringBuilder builder = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\' && i + 5 < text.length() && text.charAt(i + 1) == 'u') {
                String hex = text.substring(i + 2, i + 6);
                try {
                    builder.append((char) Integer.parseInt(hex, 16));
                    i += 6;
                    continue;
                } catch (NumberFormatException ex) {
                    // fall through to literal
                }
            }
            builder.append(c);
            i++;
        }
        return builder.toString();
    }

}
