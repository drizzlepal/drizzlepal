package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * DES 对称加解密工具执行器（支持 CBC/ECB 模式、填充切换、可选自定义 IV，密钥 8 字节）。
 *
 * <p>
 * 加密输出为 Base64（CBC 时 IV 前置随密文存储，ECB 无 IV 前缀），解密无需回传 IV； 自定义 IV 仅影响本次加密， 结果中的
 * {@code iv} 字段为小写十六进制。
 * </p>
 */
@Component
public class DesToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** DES 分组块大小（字节）。 */
    private static final int DES_BLOCK = 8;

    @Override
    public String code() {
        return "des";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "encrypt");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        String key = ExecutorParamsDomainInfraPort.requireStr(params, "key", "密钥");
        String mode = ExecutorParamsDomainInfraPort.choice(params, "mode", "CBC", "CBC", "ECB");
        String padding = ExecutorParamsDomainInfraPort.choice(params, "padding", "PKCS5Padding", "PKCS5Padding",
                "NoPadding");
        byte[] raw = key.getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[DES_BLOCK];
        System.arraycopy(raw, 0, normalized, 0, Math.min(raw.length, DES_BLOCK));
        SecretKeySpec secretKey = new SecretKeySpec(normalized, "DES");
        Base64.Encoder encoder = Base64.getEncoder();
        Base64.Decoder decoder = Base64.getDecoder();
        try {
            Cipher cipher = Cipher.getInstance("DES/" + mode + "/" + padding);
            if ("encrypt".equals(action)) {
                return encrypt(cipher, secretKey, text, encoder, mode, params);
            }
            return decrypt(cipher, secretKey, text, decoder, mode);
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("DES " + ("encrypt".equals(action) ? "加密" : "解密") + "失败",
                    ex);
        }
    }

    private Map<String, Object> encrypt(Cipher cipher, SecretKeySpec secretKey, String text, Base64.Encoder encoder,
            String mode, Map<String, Object> params) throws Exception {
        if ("ECB".equals(mode)) {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return Map.of("result", encoder.encodeToString(cipher.doFinal(text.getBytes(StandardCharsets.UTF_8))),
                    "mode", mode);
        }
        byte[] iv = ExecutorParamsDomainInfraPort.hexOrNull(params, "iv", DES_BLOCK, "IV");
        if (iv == null) {
            iv = new byte[DES_BLOCK];
            new SecureRandom().nextBytes(iv);
        }
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
        byte[] payload = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, payload, 0, iv.length);
        System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
        return Map.of("result", encoder.encodeToString(payload), "iv", ExecutorParamsDomainInfraPort.toHex(iv), "mode",
                mode);
    }

    private Map<String, Object> decrypt(Cipher cipher, SecretKeySpec secretKey, String text, Base64.Decoder decoder,
            String mode) throws Exception {
        if ("ECB".equals(mode)) {
            cipher.init(Cipher.DECRYPT_MODE, secretKey);
            return Map.of("result", new String(cipher.doFinal(decoder.decode(text)), StandardCharsets.UTF_8));
        }
        byte[] payload = decoder.decode(text);
        byte[] iv = new byte[DES_BLOCK];
        System.arraycopy(payload, 0, iv, 0, DES_BLOCK);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
        return Map.of("result",
                new String(cipher.doFinal(payload, DES_BLOCK, payload.length - DES_BLOCK), StandardCharsets.UTF_8));
    }

}
