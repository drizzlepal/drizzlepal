package com.drizzlepal.domains.tool.infrastructure.port;

import java.util.Base64;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionException;

/** Base64 编解码工具执行器。 */
@Component
public class Base64ToolExecutorAppPort implements ToolExecutorAppPort {

    @Override
    public String code() {
        return "base64";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParams.action(params, "encode");
        String text = ExecutorParams.requireStr(params, "text", "文本");
        switch (action) {
            case "encode":
                return Map.of("result",
                        Base64.getEncoder().encodeToString(text.getBytes(ExecutorParams.charset(params))));
            case "decode":
                try {
                    byte[] decoded = Base64.getDecoder().decode(text.trim());
                    return Map.of("result", new String(decoded, ExecutorParams.charset(params)));
                } catch (IllegalArgumentException ex) {
                    throw new ToolExecutionException("Base64 解码失败：内容不是合法的 Base64", ex);
                }
            default:
                throw new ToolExecutionException("不支持的动作: " + action);
        }
    }

}
