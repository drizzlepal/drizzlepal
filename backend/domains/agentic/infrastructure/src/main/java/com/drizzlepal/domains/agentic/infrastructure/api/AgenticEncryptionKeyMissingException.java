package com.drizzlepal.domains.agentic.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** 加解密统一密钥未配置异常（{@code drizzlepal.agentic.encryption.key} 为空）。 */
public class AgenticEncryptionKeyMissingException extends InfrastructureException {

    public AgenticEncryptionKeyMissingException() {
        super("agentic 加解密密钥未配置（drizzlepal.agentic.encryption.key / AGENTIC_ENCRYPTION_KEY）");
    }

}
