package com.drizzlepal.domains.agentic.api.service;

import com.drizzlepal.domains.common.api.service.ApiService;

import com.drizzlepal.domains.agentic.api.command.ApiDecryptSecretCommand;
import com.drizzlepal.domains.agentic.api.command.ApiEncryptSecretCommand;
import com.drizzlepal.domains.agentic.api.result.ApiCryptoResult;

/**
 * agentic 域跨域对称加解密门面：以域内统一密钥（{@code drizzlepal.agentic.encryption.key}）提供
 * AES/GCM 加解密，供其他域加密需要落库的敏感串（如第三方 API Key、连接凭据）。
 *
 * <p>
 * 加解密互逆：{@code decrypt(encrypt(x)) == x}；密文为 Base64 编码（IV 前置随密文存储）。
 * </p>
 */
public interface AgenticCryptoApiService extends ApiService {

    /**
     * 加密明文。
     *
     * @param command
     *        加密命令（明文）
     * @return 密文（Base64）
     */
    ApiCryptoResult encrypt(ApiEncryptSecretCommand command);

    /**
     * 解密密文。
     *
     * @param command
     *        解密命令（Base64 密文）
     * @return 明文
     */
    ApiCryptoResult decrypt(ApiDecryptSecretCommand command);

}
