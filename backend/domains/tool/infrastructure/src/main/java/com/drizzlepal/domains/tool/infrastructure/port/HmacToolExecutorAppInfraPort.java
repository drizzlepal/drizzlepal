package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/** HMAC 消息认证码工具执行器（HmacMD5/HmacSHA1/HmacSHA256/HmacSHA512，输出 Hex）。 */
@Component
public class HmacToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    @Override
    public String code() {
        return "hmac";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        String key = ExecutorParamsDomainInfraPort.requireStr(params, "key", "密钥");
        String algorithm = ExecutorParamsDomainInfraPort.str(params, "algorithm");
        String normalized = algorithm == null || algorithm.isBlank() ? "HmacSHA256" : algorithm.trim();
        if (!normalized.startsWith("Hmac") && !normalized.startsWith("HMAC")) {
            normalized = "Hmac" + normalized.replaceFirst("(?i)hmac", "");
        }
        try {
            Mac mac = Mac.getInstance(normalized);
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), normalized));
            byte[] result = mac.doFinal(text.getBytes(ExecutorParamsDomainInfraPort.charset(params)));
            StringBuilder builder = new StringBuilder(result.length * 2);
            for (byte b : result) {
                builder.append(String.format(Locale.ROOT, "%02x", b));
            }
            return Map.of("result", builder.toString(), "algorithm", normalized);
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("HMAC 计算失败: " + normalized, ex);
        }
    }

}
