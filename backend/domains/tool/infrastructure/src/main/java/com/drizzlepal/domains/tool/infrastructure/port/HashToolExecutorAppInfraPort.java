package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** 摘要哈希工具执行器（MD5/SHA-1/SHA-256/SHA-512，输出 Hex）。 */
@Component
public class HashToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "hash";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        String algorithm = ExecutorParamsDomainInfraPort.str(params, "algorithm");
        String normalized = algorithm == null || algorithm.isBlank() ? "SHA-256" : algorithm.trim().toUpperCase();
        normalized = normalized.replace("_", "-");
        try {
            MessageDigest digest = MessageDigest.getInstance(normalized);
            byte[] hashed = digest.digest(text.getBytes(ExecutorParamsDomainInfraPort.charset(params)));
            return Map.of("result", toHex(hashed), "algorithm", normalized);
        } catch (NoSuchAlgorithmException ex) {
            throw new ToolExecutionExceptionDomainException("不支持的摘要算法: " + normalized, ex);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(String.format(Locale.ROOT, "%02x", b));
        }
        return builder.toString();
    }

}
