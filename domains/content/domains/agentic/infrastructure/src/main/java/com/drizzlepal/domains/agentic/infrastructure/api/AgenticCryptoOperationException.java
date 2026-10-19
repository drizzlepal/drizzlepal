package com.drizzlepal.domains.agentic.infrastructure.api;

import com.drizzlepal.domains.common.infrastructure.exception.InfrastructureException;

/** 跨域加解密操作失败异常（算法/格式错误或密文损坏）。 */
public class AgenticCryptoOperationException extends InfrastructureException {

    public AgenticCryptoOperationException(String message, Throwable cause) {
        super(message, cause);
    }

}
