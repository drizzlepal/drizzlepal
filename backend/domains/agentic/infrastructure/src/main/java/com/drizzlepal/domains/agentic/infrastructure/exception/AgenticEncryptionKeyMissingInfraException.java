package com.drizzlepal.domains.agentic.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 加解密统一密钥未配置异常（{@code drizzlepal.agentic.encryption.key} 为空）。 */
public class AgenticEncryptionKeyMissingInfraException extends RuntimeException implements InfrastructureException {

    /** 构造加解密统一密钥未配置异常（{@code drizzlepal.agentic.encryption.key} 为空）。 */
    public AgenticEncryptionKeyMissingInfraException() {
        super("agentic 加解密密钥未配置（drizzlepal.agentic.encryption.key / AGENTIC_ENCRYPTION_KEY）");
    }

}
