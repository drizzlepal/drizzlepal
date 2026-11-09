package com.drizzlepal.domains.agentic.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 跨域加解密操作失败异常（算法/格式错误或密文损坏）。 */
public class AgenticCryptoOperationInfraException extends RuntimeException implements InfrastructureException {

    /** 构造跨域加解密操作失败异常（算法/格式错误或密文损坏）。 */
    public AgenticCryptoOperationInfraException(String message, Throwable cause) {
        super(message, cause);
    }

}
