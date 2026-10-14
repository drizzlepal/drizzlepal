package com.drizzlepal.domains.tool.infrastructure.engine;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tool.domain.exception.ToolExecutionException;

/** DES 对称加解密工具执行器（CBC + PKCS5，密钥 8 字节）。 */
@Component
public class DesToolExecutor implements ToolExecutor {

    @Override
    public String code() {
        return "des";
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> params) {
        String action = ExecutorParams.action(params, "encrypt");
        String text = ExecutorParams.requireStr(params, "text", "文本");
        String key = ExecutorParams.requireStr(params, "key", "密钥");
        byte[] raw = key.getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[8];
        System.arraycopy(raw, 0, normalized, 0, Math.min(raw.length, 8));
        SecretKeySpec secretKey = new SecretKeySpec(normalized, "DES");
        Base64.Encoder encoder = Base64.getEncoder();
        Base64.Decoder decoder = Base64.getDecoder();
        try {
            Cipher cipher = Cipher.getInstance("DES/CBC/PKCS5Padding");
            if ("encrypt".equals(action)) {
                byte[] iv = new byte[8];
                new SecureRandom().nextBytes(iv);
                cipher.init(Cipher.ENCRYPT_MODE, secretKey, new IvParameterSpec(iv));
                byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
                byte[] payload = new byte[iv.length + encrypted.length];
                System.arraycopy(iv, 0, payload, 0, iv.length);
                System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
                return Map.of("result", encoder.encodeToString(payload));
            }
            byte[] payload = decoder.decode(text);
            byte[] iv = new byte[8];
            System.arraycopy(payload, 0, iv, 0, 8);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new IvParameterSpec(iv));
            return Map.of("result",
                    new String(cipher.doFinal(payload, 8, payload.length - 8), StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new ToolExecutionException("DES " + ("encrypt".equals(action) ? "加密" : "解密") + "失败", ex);
        }
    }

}
