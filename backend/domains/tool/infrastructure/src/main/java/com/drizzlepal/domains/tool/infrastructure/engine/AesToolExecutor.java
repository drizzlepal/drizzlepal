package com.drizzlepal.domains.tool.infrastructure.engine;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.domain.exception.ToolExecutionException;

/** AES 对称加解密工具执行器（支持 CBC/GCM/ECB，密钥不足自动派生）。 */
@Component
public class AesToolExecutor implements ToolExecutor {

    @Override
    public String code() {
        return "aes";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParams.action(params, "encrypt");
        String text = ExecutorParams.requireStr(params, "text", "文本");
        String key = ExecutorParams.requireStr(params, "key", "密钥");
        String mode = ExecutorParams.str(params, "mode");
        String normalizedMode = mode == null || mode.isBlank() ? "CBC" : mode.trim().toUpperCase();
        Base64.Encoder encoder = Base64.getEncoder();
        Base64.Decoder decoder = Base64.getDecoder();
        try {
            if ("GCM".equals(normalizedMode)) {
                return executeGcm(action, text, key, decoder, encoder);
            }
            if ("ECB".equals(normalizedMode)) {
                return executeEcb(action, text, key, decoder, encoder);
            }
            return executeCbc(action, text, key, decoder, encoder);
        } catch (ToolExecutionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ToolExecutionException("AES " + ("encrypt".equals(action) ? "加密" : "解密") + "失败", ex);
        }
    }

    private Map<String, Object> executeCbc(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, 16);
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        if ("encrypt".equals(action)) {
            byte[] iv = new byte[16];
            new SecureRandom().nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
            byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return Map.of("result", encoder.encodeToString(payload));
        }
        byte[] payload = decoder.decode(text);
        byte[] iv = new byte[16];
        System.arraycopy(payload, 0, iv, 0, 16);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
        byte[] decrypted = cipher.doFinal(payload, 16, payload.length - 16);
        return Map.of("result", new String(decrypted, StandardCharsets.UTF_8));
    }

    private Map<String, Object> executeGcm(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, 16);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        if ("encrypt".equals(action)) {
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
            byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return Map.of("result", encoder.encodeToString(payload));
        }
        byte[] payload = decoder.decode(text);
        byte[] iv = new byte[12];
        System.arraycopy(payload, 0, iv, 0, 12);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
        byte[] decrypted = cipher.doFinal(payload, 12, payload.length - 12);
        return Map.of("result", new String(decrypted, StandardCharsets.UTF_8));
    }

    private Map<String, Object> executeEcb(String action, String text, String key, Base64.Decoder decoder,
            Base64.Encoder encoder) throws Exception {
        SecretKeySpec secretKey = deriveKey(key, 16);
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        if ("encrypt".equals(action)) {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            return Map.of("result",
                    encoder.encodeToString(cipher.doFinal(text.getBytes(StandardCharsets.UTF_8))));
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
