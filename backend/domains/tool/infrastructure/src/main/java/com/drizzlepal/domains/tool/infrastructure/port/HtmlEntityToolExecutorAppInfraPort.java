package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** HTML 实体编解码工具执行器。 */
@Component
public class HtmlEntityToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "html-entity";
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
        StringBuilder builder = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if (c == '&') {
                builder.append("&amp;");
            } else if (c == '<') {
                builder.append("&lt;");
            } else if (c == '>') {
                builder.append("&gt;");
            } else if (c == '"') {
                builder.append("&quot;");
            } else if (c == '\'') {
                builder.append("&#39;");
            } else if (c > 127) {
                builder.append("&#").append((int) c).append(";");
            } else {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private String decode(String text) {
        StringBuilder builder = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '&') {
                int end = text.indexOf(';', i);
                if (end == -1) {
                    builder.append(c);
                    i++;
                    continue;
                }
                String entity = text.substring(i + 1, end);
                switch (entity) {
                    case "amp" :
                        builder.append('&');
                        break;
                    case "lt" :
                        builder.append('<');
                        break;
                    case "gt" :
                        builder.append('>');
                        break;
                    case "quot" :
                        builder.append('"');
                        break;
                    case "#39" :
                    case "apos" :
                        builder.append('\'');
                        break;
                    default :
                        if (entity.startsWith("#x") || entity.startsWith("#X")) {
                            builder.append((char) Integer.parseInt(entity.substring(2), 16));
                        } else if (entity.startsWith("#")) {
                            builder.append((char) Integer.parseInt(entity.substring(1)));
                        } else {
                            builder.append('&').append(entity).append(';');
                        }
                        break;
                }
                i = end + 1;
            } else {
                builder.append(c);
                i++;
            }
        }
        return builder.toString();
    }

}
