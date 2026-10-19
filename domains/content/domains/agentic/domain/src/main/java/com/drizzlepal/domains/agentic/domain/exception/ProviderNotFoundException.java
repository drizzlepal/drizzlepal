package com.drizzlepal.domains.agentic.domain.exception;

import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 提供商未找到异常。 */
public class ProviderNotFoundException extends DomainException {

    public ProviderNotFoundException(ProviderId providerId) {
        super("提供商未找到: " + providerId.getValue());
    }
}