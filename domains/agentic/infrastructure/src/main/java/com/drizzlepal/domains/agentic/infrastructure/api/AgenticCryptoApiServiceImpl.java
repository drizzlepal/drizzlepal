package com.drizzlepal.domains.agentic.infrastructure.api;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.agentic.api.command.ApiDecryptSecretCommand;
import com.drizzlepal.domains.agentic.api.command.ApiEncryptSecretCommand;
import com.drizzlepal.domains.agentic.api.result.ApiCryptoResult;
import com.drizzlepal.domains.agentic.api.service.AgenticCryptoApiService;
import com.drizzlepal.domains.common.api.service.AbstractApiService;

/**
 * agentic 域跨域加解密门面实现：AES/GCM（128 位 IV 前置随密文存储，Base64 编码）， 密钥取
 * {@code drizzlepal.agentic.encryption.key}，不足 16 字节右补零派生。
 */
@Component
@DubboService
public class AgenticCryptoApiServiceImpl extends AbstractApiService implements AgenticCryptoApiService {

    private static final int GCM_IV_LENGTH = 12;

    private static final int GCM_TAG_BITS = 128;

    private static final int AES_KEY_LENGTH = 16;

    private final String encryptionKey;

    private SecretKeySpec secretKey;

    /**
     * 构造跨域加解密门面实现。
     *
     * @param encryptionKey
     *        域统一加密密钥（{@code drizzlepal.agentic.encryption.key}）
     */
    public AgenticCryptoApiServiceImpl(
            @Value("${drizzlepal.agentic.encryption.key:}") String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }

    private SecretKeySpec currentKey() {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new AgenticEncryptionKeyMissingException();
        }
        if (secretKey == null) {
            secretKey = deriveKey(encryptionKey);
        }
        return secretKey;
    }

    @Override
    public ApiCryptoResult encrypt(ApiEncryptSecretCommand command) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, currentKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(command.getPlaintext().getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return new ApiCryptoResult(Base64.getEncoder().encodeToString(payload));
        } catch (Exception ex) {
            throw new AgenticCryptoOperationException("加密失败", ex);
        }
    }

    @Override
    public ApiCryptoResult decrypt(ApiDecryptSecretCommand command) {
        try {
            byte[] payload = Base64.getDecoder().decode(command.getCiphertext());
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, currentKey(),
                    new GCMParameterSpec(GCM_TAG_BITS, payload, 0, GCM_IV_LENGTH));
            byte[] decrypted = cipher.doFinal(payload, GCM_IV_LENGTH, payload.length - GCM_IV_LENGTH);
            return new ApiCryptoResult(new String(decrypted, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new AgenticCryptoOperationException("解密失败", ex);
        }
    }

    private SecretKeySpec deriveKey(String key) {
        byte[] raw = key.getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[AES_KEY_LENGTH];
        System.arraycopy(raw, 0, normalized, 0, Math.min(raw.length, AES_KEY_LENGTH));
        return new SecretKeySpec(normalized, "AES");
    }

}
