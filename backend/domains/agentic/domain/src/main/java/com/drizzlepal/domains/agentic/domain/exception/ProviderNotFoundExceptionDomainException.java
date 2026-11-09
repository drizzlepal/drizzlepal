package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 提供商未找到异常。 */
public class ProviderNotFoundExceptionDomainException extends DomainException {

    /** 构造提供商未找到异常。 */
    public ProviderNotFoundExceptionDomainException(ProviderIdDomainValueObj providerId) {
        super("提供商未找到: " + providerId.getValue());
    }
}