package com.drizzlepal.domains.tool.infrastructure.port;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** URL 编解码工具执行器。 */
@Component
public class UrlToolExecutorAppPort implements ToolExecutorAppPort {

    @Override
    public String code() {
        return "url";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainPort.action(params, "encode");
        String text = ExecutorParamsDomainPort.requireStr(params, "text", "文本");
        switch (action) {
            case "encode":
                return Map.of("result", URLEncoder.encode(text, StandardCharsets.UTF_8));
            case "decode":
                try {
                    return Map.of("result", URLDecoder.decode(text, StandardCharsets.UTF_8));
                } catch (IllegalArgumentException ex) {
                    throw new ToolExecutionExceptionDomainException("URL 解码失败：包含非法转义序列", ex);
                }
            default:
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

}
