package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Base64;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** Base64 编解码工具执行器。 */
@Component
public class Base64ToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "base64";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "encode");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        switch (action) {
            case "encode" :
                return Map.of("result", Base64.getEncoder()
                        .encodeToString(text.getBytes(ExecutorParamsDomainInfraPort.charset(params))));
            case "decode" :
                try {
                    byte[] decoded = Base64.getDecoder().decode(text.trim());
                    return Map.of("result", new String(decoded, ExecutorParamsDomainInfraPort.charset(params)));
                } catch (IllegalArgumentException ex) {
                    throw new ToolExecutionExceptionDomainException("Base64 解码失败：内容不是合法的 Base64", ex);
                }
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

}
