package com.drizzlepal.domains.tool.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.application.port.ToolExecutorAppPort;
import com.drizzlepal.domains.tool.domain.exception.ToolExecutionExceptionDomainException;

/**
 * AES 对称加解密工具执行器（支持 CBC/GCM/ECB 模式、CBC/ECB 填充切换、可选自定义 IV，密钥不足自动派生）。
 *
 * <p>
 * 加密输出统一为 Base64（IV 前置随密文存储，ECB 无 IV 前缀），故解密无需回传 IV；自定义 IV
 * 仅影响本次加密（用于确定性密文场景），生成结果中的 {@code iv} 字段为小写十六进制。
 * </p>
 */
@Component
public class AesToolExecutorAppInfraPort implements ToolExecutorAppPort, InfrastructurePort {

    /** AES 分组块大小（字节）。 */
    private static final int AES_BLOCK = 16;

    /** GCM 模式 IV 长度（字节）。 */
    private static final int GCM_IV = 12;

    @Override
    public String code() {
        return "aes";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParamsDomainInfraPort.action(params, "encrypt");
        String text = ExecutorParamsDomainInfraPort.requireStr(params, "text", "文本");
        String key = ExecutorParamsDomainInfraPort.requireStr(params, "key", "密钥");
        String mode = ExecutorParamsDomainInfraPort.choice(params, "mode", "CBC", "CBC", "GCM", "ECB");
        String padding = ExecutorParamsDomainInfraPort.choice(params, "padding", "PKCS5Padding", "PKCS5Padding",
                "NoPadding");
        Base64.Encoder encoder = Base64.getEncoder();
        Base64.Decoder decoder = Base64.getDecoder();
        try {
            if ("GCM".equals(mode)) {
                return executeGcm(action, text, key, decoder, encoder, params);
            }
            if ("ECB".equals(mode)) {
                return executeEcb(action, text, key, decoder, encoder, padding, mode);
            }
            return executeCbc(action, text, key, decoder, encoder, padding, mode, params);
        } catch (ToolExecutionExceptionDomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionExceptionDomainException("AES " + ("encrypt".equals(action) ? "加密" : "解密") + "失败",
                    ex);
        }
    }

    private Map<String, Object> executeCbc(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder, String padding, String mode, Map<String, Object> params) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, AES_BLOCK);
        Cipher cipher = Cipher.getInstance("AES/CBC/" + padding);
        if ("encrypt".equals(action)) {
            byte[] iv = ExecutorParamsDomainInfraPort.hexOrNull(params, "iv", AES_BLOCK, "IV");
            if (iv == null) {
                iv = new byte[AES_BLOCK];
                new SecureRandom().nextBytes(iv);
            }
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
            byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return Map.of("result", encoder.encodeToString(payload), "iv", ExecutorParamsDomainInfraPort.toHex(iv),
                    "mode", mode);
        }
        byte[] payload = decoder.decode(text);
        byte[] iv = new byte[AES_BLOCK];
        System.arraycopy(payload, 0, iv, 0, AES_BLOCK);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] decrypted = cipher.doFinal(payload, AES_BLOCK, payload.length - AES_BLOCK);
        return Map.of("result", new String(decrypted, StandardCharsets.UTF_8));
    }

    private Map<String, Object> executeGcm(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder, Map<String, Object> params) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, AES_BLOCK);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        if ("encrypt".equals(action)) {
            byte[] iv = ExecutorParamsDomainInfraPort.hexOrNull(params, "iv", GCM_IV, "IV");
            if (iv == null) {
                iv = new byte[GCM_IV];
                new SecureRandom().nextBytes(iv);
            }
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return Map.of("result", encoder.encodeToString(payload), "iv", ExecutorParamsDomainInfraPort.toHex(iv),
                    "mode", "GCM");
        }
        byte[] payload = decoder.decode(text);
        byte[] iv = new byte[GCM_IV];
        System.arraycopy(payload, 0, iv, 0, GCM_IV);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
        byte[] decrypted = cipher.doFinal(payload, GCM_IV, payload.length - GCM_IV);
        return Map.of("result", new String(decrypted, StandardCharsets.UTF_8));
    }

    private Map<String, Object> executeEcb(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder, String padding, String mode) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, AES_BLOCK);
        Cipher cipher = Cipher.getInstance("AES/ECB/" + padding);
        if ("encrypt".equals(action)) {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return Map.of("result", encoder.encodeToString(cipher.doFinal(text.getBytes(StandardCharsets.UTF_8))),
                    "mode", mode);
        }
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        return Map.of("result", new String(cipher.doFinal(decoder.decode(text)), StandardCharsets.UTF_8));
    }

    private SecretKeySpec deriveKey(String key, int length) {
        byte[] raw = key.getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[length];
        System.arraycopy(raw, 0, normalized, 0, Math.min(raw.length, length));
        return new SecretKeySpec(normalized, "AES");
    }

}
