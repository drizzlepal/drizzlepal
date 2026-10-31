package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 十六进制编解码工具执行器。 */
@Component
public class HexToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "hex";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "encode");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        switch (action) {
            case "encode" :
                return Map.of("result", toHex(text.getBytes(ExecutorParamsDomainInfraPort.charset(params))));
            case "decode" :
                String cleaned = text.trim().replaceAll("[\\s,:]", "").toLowerCase();
                if (cleaned.startsWith("0x")) {
                    cleaned = cleaned.substring(2);
                }
                if (cleaned.length() % 2 != 0 || !cleaned.matches("[0-9a-f]+")) {
                    throw new ToolExecutionExceptionDomainException("十六进制解码失败：内容不是合法的十六进制字符串");
                }
                byte[] bytes = new byte[cleaned.length() / 2];
                for (int i = 0; i < bytes.length; i++) {
                    bytes[i] = (byte) Integer.parseInt(cleaned.substring(i * 2, i * 2 + 2), 16);
                }
                return Map.of("result", new String(bytes, ExecutorParamsDomainInfraPort.charset(params)));
            default :
                throw new ToolExecutionExceptionDomainException("不支持的动作: " + action);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return builder.toString();
    }

}
