package com.drizzlepal.domains.agentic.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.agentic.api.AgenticCryptoRpcApi;
import com.drizzlepal.domains.agentic.api.command.DecryptSecretRpcApiCommand;
import com.drizzlepal.domains.agentic.api.command.EncryptSecretRpcApiCommand;
import com.drizzlepal.domains.agentic.api.result.CryptoRpcApiResult;
import com.drizzlepal.domains.agentic.infrastructure.exception.AgenticCryptoOperationInfraException;
import com.drizzlepal.domains.agentic.infrastructure.exception.AgenticEncryptionKeyMissingInfraException;

/**
 * agentic 域跨域加解密门面实现：AES/GCM（128 位 IV 前置随密文存储，Base64 编码）， 密钥取
 * {@code drizzlepal.agentic.encryption.key}，不足 16 字节右补零派生。
 */
@Component
@DubboService
public class AgenticCryptoRpcInfraApi implements AgenticCryptoRpcApi, InfrastructureApi {

    /** GCM 模式初始化向量长度（字节）。 */
    private static final int GCM_IV_LENGTH = 12;

    /** GCM 模式标签长度（位）。 */
    private static final int GCM_TAG_BITS = 128;

    /** AES 密钥长度（字节）。 */
    private static final int AES_KEY_LENGTH = 16;

    /** 加密密钥（来自配置 drizzlepal.agentic.encryption.key）。 */
    private final String encryptionKey;

    /** 当前派生的 SecretKeySpec（惰性初始化）。 */
    private SecretKeySpec secretKey;

    /**
     * 构造跨域加解密门面实现。
     *
     * @param encryptionKey
     *        域统一加密密钥（{@code drizzlepal.agentic.encryption.key}）
     */
    public AgenticCryptoRpcInfraApi(@Value("${drizzlepal.agentic.encryption.key:}") String encryptionKey) {
        this.encryptionKey = encryptionKey;
    }

    private SecretKeySpec currentKey() {
        if (encryptionKey == null || encryptionKey.isBlank()) {
            throw new AgenticEncryptionKeyMissingInfraException();
        }
        if (secretKey == null) {
            secretKey = deriveKey(encryptionKey);
        }
        return secretKey;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.agentic.crypto")
    public CryptoRpcApiResult encrypt(EncryptSecretRpcApiCommand command) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            cipher.init(Cipher.ENCRYPT_MODE, currentKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(command.getPlaintext().getBytes(StandardCharsets.UTF_8));
            byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return new CryptoRpcApiResult(Base64.getEncoder().encodeToString(payload));
        } catch (Exception ex) {
            throw new AgenticCryptoOperationInfraException("加密失败", ex);
        }
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.agentic.crypto")
    public CryptoRpcApiResult decrypt(DecryptSecretRpcApiCommand command) {
        try {
            byte[] payload = Base64.getDecoder().decode(command.getCiphertext());
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, currentKey(),
                    new GCMParameterSpec(GCM_TAG_BITS, payload, 0, GCM_IV_LENGTH));
            byte[] decrypted = cipher.doFinal(payload, GCM_IV_LENGTH, payload.length - GCM_IV_LENGTH);
            return new CryptoRpcApiResult(new String(decrypted, StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new AgenticCryptoOperationInfraException("解密失败", ex);
        }
    }

    private SecretKeySpec deriveKey(String key) {
        byte[] raw = key.getBytes(StandardCharsets.UTF_8);
        byte[] normalized = new byte[AES_KEY_LENGTH];
        System.arraycopy(raw, 0, normalized, 0, Math.min(raw.length, AES_KEY_LENGTH));
        return new SecretKeySpec(normalized, "AES");
    }

}
